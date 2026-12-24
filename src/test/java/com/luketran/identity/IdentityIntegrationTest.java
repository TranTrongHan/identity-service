package com.luketran.identity;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.luketran.identity.config.IdentityAuditor;
import com.luketran.identity.dto.request.RefreshTokenRequest;
import com.luketran.identity.helper.PasswordHelper;
import com.luketran.identity.helper.RandomHelper;
import com.luketran.identity.service.AccountLogoutService;
import com.luketran.identity.service.GoogleOAuthClient;
import com.luketran.identity.service.IdentityService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.hantran.boot.security.currentuser.CurrentUserProvider;
import org.hantran.boot.security.currentuser.JwtCurrentUserProvider;
import org.hantran.boot.security.handler.HantranAccessDeniedHandler;
import org.hantran.boot.security.handler.HantranAuthenticationEntryPoint;
import org.hantran.boot.web.error.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.data.domain.AuditorAware;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpMethod.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.config.name=identity-it",
        "server.address=127.0.0.1",
        "spring.datasource.url=jdbc:postgresql://127.0.0.1:${IDENTITY_IT_PORT}/identity_it?logServerErrorDetail=false",
        "spring.datasource.username=identity_it",
        "spring.datasource.password=${IDENTITY_IT_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.open-in-view=false",
        "identity.setup.enabled=true",
        "identity.setup.secret=integration-only",
        "identity.setup.expires-at=2099-01-01T00:00:00Z",
        "spring.flyway.enabled=true"
})
@EnabledIfEnvironmentVariable(named = "IDENTITY_IT_PORT", matches = "[0-9]{4,5}")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class IdentityIntegrationTest {
    private static final String KEY = UUID.randomUUID().toString() + UUID.randomUUID();
    private static final String APPS = "/Admin/App";
    private static final String FORCE_LOGOUT = "/Identity/ForceLogout";
    private static final String REFRESH = "/Identity/RefreshToken";

    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transactions;
    @Autowired IdentityAuditor auditor;
    @MockitoBean GoogleOAuthClient googleOAuthClient;
    @LocalServerPort int port;

    private RestClient client;
    private UUID appId;
    private UUID adminId;
    private String identityKey;
    private static final String SETUP_SECRET = "integration-only";

    @Test
    void usesIdentityAuditorAndHantranExceptionHandler(@Autowired ApplicationContext context) {
        assertThat(context.getBeansOfType(AuditorAware.class).values()).containsExactly(auditor);
        assertThat(context.getBeansOfType(GlobalExceptionHandler.class)).hasSize(1);
    }

    @Test
    void registersHantranSecurityDefaultsAlongsideIdentityChains(@Autowired ApplicationContext context) {
        assertThat(context.getBeansOfType(AuthenticationEntryPoint.class).values())
                .singleElement().isInstanceOf(HantranAuthenticationEntryPoint.class);
        assertThat(context.getBeansOfType(AccessDeniedHandler.class).values())
                .singleElement().isInstanceOf(HantranAccessDeniedHandler.class);
        assertThat(context.getBeansOfType(CurrentUserProvider.class).values())
                .singleElement().isInstanceOf(JwtCurrentUserProvider.class);
        assertThat(context.getBeansOfType(JwtAuthenticationConverter.class)).hasSize(1);
    }

    @Test
    void usesBearerOnlyOnAdminAndForceLogoutChains(@Autowired ApplicationContext context) {
        var chains = context.getBeansOfType(SecurityFilterChain.class);
        assertThat(chains).containsOnlyKeys("publicChain", "adminChain", "forceLogoutChain");
        assertThat(chains.get("publicChain").getFilters()).noneMatch(BearerTokenAuthenticationFilter.class::isInstance);
        for (String chain : List.of("adminChain", "forceLogoutChain")) {
            assertThat(chains.get(chain).getFilters()).filteredOn(BearerTokenAuthenticationFilter.class::isInstance)
                    .hasSize(1);
        }
    }

    @BeforeAll
    void initializeIdentity() throws Exception {
        client = RestClient.builder().baseUrl("http://127.0.0.1:" + port)
                .defaultStatusHandler(status -> status.isError(), (request, response) -> {
                    // Assert the actual error status and JSON in each test.
                }).build();
        String docs = client.get().uri("/v3/api-docs").retrieve().body(String.class);
        assertThat(docs).contains("/Identity/Login/Password").doesNotContain("/Setup/Initialize", "/Identity/ResetPassword");
        Map<String, Object> properties = JsonPath.read(docs, "$.components.schemas.ApiResponse.properties");
        assertThat(properties).containsOnlyKeys("meta", "data");
        assertThat(setup(null)).isEqualTo(403);
        assertThat(setup("incorrect")).isEqualTo(403);
        // Before initialization, even the correct secret in the wrong header must fail.
        assertThat(setup(null, SETUP_SECRET)).isEqualTo(403);

        jdbc.execute("alter table app_access add constraint simulate_failure check (scope <> 'admin')");
        try {
            assertThat(setup(SETUP_SECRET)).isEqualTo(500);
            for (String table : List.of("app", "account", "account_auth", "app_access")) {
                assertThat(jdbc.queryForObject("select count(*) from " + table, Integer.class)).isZero();
            }
            assertThat(jdbc.queryForObject("select initialized_at is null from setup_state", Boolean.class)).isTrue();
        } finally {
            jdbc.execute("alter table app_access drop constraint simulate_failure");
        }

        var barrier = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<Integer> call = () -> {
                barrier.await(10, TimeUnit.SECONDS);
                return setup(SETUP_SECRET);
            };
            var first = pool.submit(call);
            var second = pool.submit(call);
            assertThat(List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(204, 403);
        }
        appId = jdbc.queryForObject("select id from app", UUID.class);
        identityKey = jdbc.queryForObject("select signing_key from app", String.class);
        adminId = jdbc.queryForObject("select id from account where token_version = 0", UUID.class);
        for (String table : List.of("app", "account", "account_auth", "app_access")) {
            assertThat(jdbc.queryForList("select created_by from " + table, String.class))
                    .isNotEmpty().containsOnly("BOOTSTRAP");
        }
        assertAdminToken(login("itadmin", "test-password", 200).read("$.data.accessToken"));
        createUser(UUID.randomUUID(), "itreader", "reader");
    }

    private int setup(String secret) {
        return setup(secret, null);
    }

    private int setup(String secret, String bearer) {
        var request = client.post().uri("/Setup/Initialize").contentType(MediaType.APPLICATION_JSON);
        if (bearer != null) request.headers(headers -> headers.setBearerAuth(bearer));
        if (secret != null) request.header("X-Setup-Secret", secret);
        var response = request.body("""
                {"username":"itadmin","password":"test-password","email":"admin@example.test"}
                """).retrieve().toEntity(String.class);
        if (response.getStatusCode().value() == 204) {
            assertThat(response.getBody()).isNullOrEmpty();
        } else {
            assertThat(response.getBody()).doesNotContain(SETUP_SECRET, "test-password", "signingKey",
                    "simulate_failure", "insert into", "SQLException");
            int status = response.getStatusCode().value();
            var error = JsonPath.parse(response.getBody());
            assertErrorEnvelope(error, status);
            assertError(error, status == 403 ? "ACCESS_DENIED" : "INTERNAL_ERROR");
        }
        return response.getStatusCode().value();
    }

    @Test
    void auditContextIsClearedOnCommitAndRollback() {
        transactions.executeWithoutResult(status -> {
            auditor.bootstrap();
            assertThat(auditor.getCurrentAuditor()).contains("BOOTSTRAP");
            status.setRollbackOnly();
        });
        transactions.executeWithoutResult(status -> {
            assertThat(auditor.getCurrentAuditor()).isEmpty();
            auditor.system();
            assertThat(auditor.getCurrentAuditor()).contains("SYSTEM");
        });
        assertThat(auditor.getCurrentAuditor()).isEmpty();
    }

    @Test
    void changingAuditorWithinOneTransactionDoesNotLeakSystemToTheNext() {
        transactions.executeWithoutResult(status -> {
            auditor.system();
            auditor.authenticated(adminId);
            assertThat(auditor.getCurrentAuditor()).contains(adminId.toString());
        });
        transactions.executeWithoutResult(status -> assertThat(auditor.getCurrentAuditor()).isEmpty());
    }

    @Test
    void setupStaysLockedAfterSoftDelete() {
        jdbc.update("update account set deleted_at = now() where id = ?", adminId);
        try {
            assertThat(setup(SETUP_SECRET)).isEqualTo(403);
            login("itadmin", "test-password", 401);
        } finally {
            jdbc.update("update account set deleted_at = null where id = ?", adminId);
        }
    }

    private void createUser(UUID id, String username, String scope) {
        jdbc.update("""
                insert into account (id, name, secret_key, password, wrong_login_count, created_at, updated_at)
                values (?, ?, 'test', ?, 0, now(), now())
                """, id, username, PasswordHelper.hashPassword("test-password", "test"));
        jdbc.update("""
                insert into account_auth (id, account_id, field_type, field_value, created_at, updated_at)
                values (?, ?, 1, ?, now(), now())
                """, UUID.randomUUID(), id, username);
        jdbc.update("""
                insert into app_access (id, account_id, app_id, scope, created_at, updated_at)
                values (?, ?, ?, ?, now(), now())
                """, UUID.randomUUID(), id, appId, scope);
    }

    @Test
    void nimbusVerifiesHs512LoginTokensForBothApps() {
        String adminToken = login("itadmin", "test-password", 200).read("$.data.accessToken");
        assertHs512LoginToken(adminToken, identityKey, "IDENTITY");

        String sampleKey = RandomHelper.generateSecretKey(128);
        UUID sampleId = createAppWithAdminAccess(adminToken, "HANTRAN_SAMPLE", sampleKey);
        jdbc.update("update app_access set scope = 'admin' where app_id = ?", sampleId);
        String sampleToken = request(POST, "/Identity/Login/Password", null, """
                {"username":"itadmin","password":"test-password","appCode":"HANTRAN_SAMPLE"}
                """, 200).read("$.data.accessToken");
        assertHs512LoginToken(sampleToken, sampleKey, "HANTRAN_SAMPLE");
        assertThat(Jwts.parser().verifyWith(Keys.hmacShaKeyFor(sampleKey.getBytes(StandardCharsets.UTF_8)))
                .build().parseSignedClaims(sampleToken).getPayload().get("scope")).isEqualTo("admin");
        assertThat(request(GET, FORCE_LOGOUT, sampleToken, null, 200).read("$.data", Boolean.class)).isFalse();
        for (String path : List.of(APPS + "/All", "/AppPermission/All", "/AppRole/All")) {
            securityError(GET, path, sampleToken, null, 401);
        }
    }

    @Test
    void loginWithInvalidStoredKeyReturnsInternalErrorWithoutCreatingSession() {
        String token = login("itadmin", "test-password", 200).read("$.data.accessToken");
        UUID appId = createAppWithAdminAccess(token, "LEGACY", RandomHelper.generateSecretKey(64));
        String shortKey = RandomHelper.generateSecretKey(32);
        assertThat(jdbc.update("update app set signing_key = ? where id = ?", shortKey, appId)).isOne();

        var error = request(POST, "/Identity/Login/Password", null, """
                {"username":"itadmin","password":"test-password","appCode":"LEGACY"}
                """, 500);

        assertError(error, "INTERNAL_ERROR");
        assertThat(error.jsonString()).doesNotContain(shortKey, "HS512", "IllegalStateException");
        assertThat(jdbc.queryForObject("select count(*) from account_session where app_id = ?",
                Long.class, appId)).isZero();
    }

    private UUID createAppWithAdminAccess(String token, String code, String key) {
        DocumentContext app = request(POST, APPS, token, """
                {"code":"%s","name":"%s","signingKey":"%s"}
                """.formatted(code, code, key), 200);
        UUID appId = UUID.fromString(app.read("$.data"));
        jdbc.update("""
                insert into app_access (id, account_id, app_id, scope, created_at, updated_at)
                values (?, ?, ?, 'greeting.read', now(), now())
                """, UUID.randomUUID(), adminId, appId);
        return appId;
    }

    private void assertHs512LoginToken(String token, String signingKey, String issuer) {
        var key = new SecretKeySpec(signingKey.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
        var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS512).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        var jwt = decoder.decode(token);
        assertThat(jwt.getHeaders().get("alg")).isEqualTo("HS512");
        assertThat(jwt.getClaimAsString("id")).isEqualTo(adminId.toString());
    }

    @Test
    void loginIssuesSignedTokenAndPersistsSession() {
        DocumentContext tokens = login("itadmin", "test-password", 200);
        assertAdminToken(tokens.read("$.data.accessToken"));
        UUID session = UUID.fromString(tokens.read("$.data.refreshToken"));
        assertThat(jdbc.queryForObject("""
                select count(*) from account_session
                where id = ? and account_id = ? and app_id = ? and expired_at > now()
                """, Integer.class, session, adminId, appId)).isEqualTo(1);
    }

    @Test
    void rejectsWrongPassword() {
        UUID id = UUID.randomUUID();
        createUser(id, "itwrong", "reader");
        assertError(login("itwrong", "wrong", 401), "AUTHENTICATION_FAILED");
        assertThat(jdbc.queryForObject("""
                select wrong_login_count = 1 and updated_by = 'SYSTEM' from account where id = ?
                """, Boolean.class, id)).isTrue();
        login("itwrong", "test-password", 200);
        assertThat(jdbc.queryForObject("""
                select wrong_login_count = 0 and updated_by = id::text from account where id = ?
                """, Boolean.class, id)).isTrue();
    }

    @Test
    void rejectsCorrectPasswordDuringLockWithoutRevealingLockTime() {
        UUID id = UUID.randomUUID();
        createUser(id, "itlocked", "reader");
        for (int attempt = 1; attempt <= 3; attempt++) {
            assertError(login("itlocked", "wrong", 401), "AUTHENTICATION_FAILED");
        }
        assertThat(jdbc.queryForObject("""
                select wrong_login_count = 3 and access_denied_until > now() from account where id = ?
                """, Boolean.class, id)).isTrue();

        DocumentContext denied = login("itlocked", "test-password", 401);
        assertError(denied, "AUTHENTICATION_FAILED");
        assertThat(denied.jsonString()).contains("Invalid credentials").doesNotContain("lockedUntil");

        jdbc.update("update account set access_denied_until = now() - interval '1 minute' where id = ?", id);
        login("itlocked", "test-password", 200);
        assertThat(jdbc.queryForObject("""
                select wrong_login_count = 0 and access_denied_until is null from account where id = ?
                """, Boolean.class, id)).isTrue();
    }

    @Test
    void passwordLoginAndRepeatedRefreshPreserveAccountTokenVersion() {
        UUID id = UUID.randomUUID();
        createUser(id, "itversion", "reader");
        jdbc.update("update account set token_version = 7 where id = ?", id);

        DocumentContext tokens = login("itversion", "test-password", 200);
        assertTokenVersion(tokens, id, 7);
        for (int i = 0; i < 10; i++) {
            tokens = refresh(tokens.read("$.data.refreshToken", String.class), 200);
            assertTokenVersion(tokens, id, 7);
            assertThat(jdbc.queryForObject("select token_version from account where id = ?", Long.class, id))
                    .isEqualTo(7L);
        }
    }

    private void assertTokenVersion(DocumentContext tokens, UUID owner, long expectedVersion) {
        String token = tokens.read("$.data.accessToken");
        Claims claims = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(identityKey.getBytes(StandardCharsets.UTF_8)))
                .build().parseSignedClaims(token).getPayload();
        assertThat(claims.get("id")).isEqualTo(owner.toString());
        assertThat(claims.get("tokenVersion", Long.class)).isEqualTo(expectedVersion);
    }

    @Test
    void refreshExtendsSessionAndIssuesUsableAccessToken() {
        String session = login("itadmin", "test-password", 200).read("$.data.refreshToken");
        jdbc.update("update account_session set expired_at = now() + interval '2 minutes' where id = ?",
                UUID.fromString(session));
        DocumentContext tokens = refresh(session, 200);
        assertThat(tokens.read("$.data.refreshToken", String.class)).isEqualTo(session);
        String token = tokens.read("$.data.accessToken");
        assertAdminToken(token);
        request(GET, APPS + "/All", token, null, 200);
        assertThat(jdbc.queryForObject("""
                select expired_at > now() + interval '30 minutes' from account_session where id = ?
                """, Boolean.class, UUID.fromString(session))).isTrue();
    }

    @Test
    void rejectsUnknownSession() {
        assertError(refresh(UUID.randomUUID().toString(), 401), "SESSION_INVALID");
    }

    @Test
    void rejectsShortSigningKeyWithoutExposingItOrCreatingApp() {
        String token = login("itadmin", "test-password", 200).read("$.data.accessToken");
        String shortKey = "a".repeat(63);
        var error = request(POST, APPS, token, """
                {"code":"SHORT_KEY","name":"Short key","signingKey":"%s"}
                """.formatted(shortKey), 400);
        assertError(error, "VALIDATION_ERROR");
        assertThat(error.read("$.data[0].field", String.class)).isEqualTo("signingKey");
        assertThat(error.read("$.data[0].message", String.class))
                .isEqualTo("Signing key phải có ít nhất 64 byte UTF-8");
        assertThat(error.jsonString()).doesNotContain(shortKey);
        assertThat(jdbc.queryForObject("select count(*) from app where code = 'SHORT_KEY'", Long.class)).isZero();
    }

    @Test
    void adminCanCreateListUpdateAndSoftDeleteApp() {
        String token = login("itadmin", "test-password", 200).read("$.data.accessToken");
        DocumentContext created = request(POST, APPS, token, """
                {"code":"LAB","name":"Lab","signingKey":"%s","tokenLifetimeMinutes":10,"sessionLifetimeMinutes":60}
                """.formatted(KEY), 200);
        UUID id = UUID.fromString(created.read("$.data"));
        assertThat(appNames(token, id)).containsExactly("Lab");
        requestWithNullData(PUT, APPS + "/" + id, token, """
                {"name":"Lab updated"}
                """);
        assertThat(appNames(token, id)).containsExactly("Lab updated");
        requestWithNullData(DELETE, APPS + "/" + id, token, null);
        assertThat(appNames(token, id)).isEmpty();
        assertThat(jdbc.queryForObject("select deleted_at is not null and created_by = ? and updated_by = ? from app where id = ?",
                Boolean.class, adminId.toString(), adminId.toString(), id))
                .isTrue();
    }

    @Test
    void forceLogoutKeepsOnlyAdminPutAndClientGetWithoutLegacyTable() {
        String docs = client.get().uri("/v3/api-docs").retrieve().body(String.class);
        Map<String, Object> admin = JsonPath.read(docs, "$.paths['/Admin/Account/{id}/ForceLogout']");
        assertThat(admin).containsKey("put").doesNotContainKey("get");
        Map<String, Object> user = JsonPath.read(docs, "$.paths['/Identity/ForceLogout']");
        assertThat(user).containsKey("get");
        assertThat(jdbc.queryForObject("select to_regclass('public.account_logout') is null", Boolean.class))
                .isTrue();
    }

    @Test
    void accountDetailsIncludeAuthAccessAndSessionWithoutSecrets() {
        var tokens = login("itadmin", "test-password", 200);
        String token = tokens.read("$.data.accessToken");
        String refreshToken = tokens.read("$.data.refreshToken");
        var details = request(GET, "/Admin/Account/" + adminId, token, null, 200);
        assertThat(details.<List<String>>read("$.data.authMethods[*].fieldValue")).containsExactlyInAnyOrder("itadmin", "admin@example.test");
        assertThat(details.<List<String>>read("$.data.appAccesses[*].appCode")).contains("IDENTITY");
        assertThat(details.<List<String>>read("$.data.sessions[*].appCode")).contains("IDENTITY");
        List<Map<String, Object>> sessions = details.read("$.data.sessions");
        assertThat(sessions).isNotEmpty().allSatisfy(session ->
                assertThat(session).containsOnlyKeys("appCode", "createdAt", "expiredAt"));
        assertThat(details.jsonString()).doesNotContain("secretKey", "password", "signingKey", KEY,
                "refreshToken", refreshToken);
    }

    @Test
    void createdAccountCanLogInUntilAdminRevokesSessionAndDeletesAccess() {
        String token = login("itadmin", "test-password", 200).read("$.data.accessToken");
        String id = request(POST, "/Admin/Account", token, """
                {"name":"itmember","userName":"itmember","password":"test-password"}
                """, 200).read("$.data");
        String accessId = request(POST, "/Admin/AppAccess", token, """
                {"accountId":"%s","appCode":"IDENTITY"}
                """.formatted(id), 200).read("$.data");
        String path = "/Admin/AppAccess/IDENTITY/" + id;
        requestWithNullData(PUT, "/Admin/AppAccess/" + accessId, token, """
                {"scope":"reader"}
                """);
        var access = request(GET, path, token, null, 200);
        assertThat(access.read("$.data.id", String.class)).isEqualTo(accessId);
        assertThat(access.jsonString()).doesNotContain("signingKey", "googleClientSecret", "password", KEY);

        String session = login("itmember", "test-password", 200).read("$.data.refreshToken");
        String logout = "/Admin/Account/" + id + "/ForceLogout";
        requestWithNullData(PUT, logout, token, null);
        assertError(refresh(session, 401), "SESSION_INVALID");
        requestWithNullData(DELETE, "/Admin/AppAccess/" + accessId, token, null);
        assertError(request(GET, path, token, null, 404), "RESOURCE_NOT_FOUND");
        requestWithNullData(DELETE, "/Admin/Account/" + id, token, null);
        var active = request(GET, "/Admin/Account?name=itmember", token, null, 200);
        assertThat(active.read("$.data.total", Integer.class)).isZero();
        var inactive = request(GET, "/Admin/Account?name=itmember&status=INACTIVE", token, null, 200);
        assertThat(inactive.read("$.data.items[0].id", String.class)).isEqualTo(id);
    }

    @Test
    void rolePermissionsCanBeAssignedAndReplaced() {
        String token = login("itadmin", "test-password", 200).read("$.data.accessToken");
        String app = request(POST, APPS, token, """
                {"code":"RBAC","name":"RBAC","signingKey":"%s","tokenLifetimeMinutes":10,"sessionLifetimeMinutes":60}
                """.formatted(KEY), 200).read("$.data");
        String role = request(POST, "/Admin/AppRole", token, """
                {"appId":"%s","code":"viewer","name":"Viewer"}
                """.formatted(app), 200).read("$.data");
        requestWithNullData(PUT, "/Admin/AppRole/" + role, token, """
                {"name":"Read only"}
                """);
        for (String endpoint : List.of("/Admin/AppRole/All", "/AppRole/All")) {
            List<String> names = request(GET, endpoint, token, null, 200)
                    .read("$.data[?(@.id == '" + role + "')].name");
            assertThat(names).containsExactly("Read only");
        }
        requestWithNullData(POST, "/Admin/AppPermission/Setup", token, """
                {"appCode":"RBAC","permissions":[{"code":"read","name":"Read","includePermissionCodes":[]}]}
                """);
        String permission = request(GET, "/Admin/AppPermission/All?appCode=RBAC", token, null, 200)
                .read("$.data[0].id");
        assertThat(request(GET, "/AppPermission/All?appCode=RBAC", token, null, 200)
                .read("$.data[0].id", String.class)).isEqualTo(permission);
        request(POST, "/Admin/AppPermission/Setup", token, """
                {"appCode":"RBAC","permissions":[{"id":"%s","code":"edit","name":"Edit"}]}
                """.formatted(UUID.randomUUID()), 404);
        assertThat(request(GET, "/Admin/AppPermission/All?appCode=RBAC", token, null, 200)
                .read("$.data[0].id", String.class)).isEqualTo(permission);
        String path = "/Admin/AppRole/" + role + "/Permission";
        String body = """
                {"permissionIds":["%s"]}
                """.formatted(permission);
        requestWithNullData(PUT, path, token, body);
        requestWithNullData(PUT, path, token, body);
        assertThat(jdbc.queryForList("select permission_id from app_role_permission where role_id = ?",
                UUID.class, UUID.fromString(role))).containsExactly(UUID.fromString(permission));
        requestWithNullData(DELETE, "/Admin/AppRole/" + role, token, null);
        requestWithNullData(DELETE, "/Admin/AppPermission/" + permission, token, null);
    }

    @Test
    void onlyAdminCanResetPassword() {
        UUID id = UUID.randomUUID();
        createUser(id, "itreset", "reader");
        String path = "/Identity/ResetPassword";
        securityError(POST, path, null, """
                {"appCode":"IDENTITY","email":"admin@example.test"}
                """, 401);
        securityError(PUT, path, null, "{}", 401);
        String admin = login("itadmin", "test-password", 200).read("$.data.accessToken");
        securityError(POST, path, admin, "{}", 403);
        requestWithNullData(PUT, "/Admin/Account/" + id + "/Password", admin, """
                {"newPassword":"changed-password"}
                """);
        assertThat(jdbc.queryForObject("select updated_by from account where id = ?", String.class, id))
                .isEqualTo(adminId.toString());
        login("itreset", "changed-password", 200);
    }

    @Test
    void loginAndRefreshAuditTheSessionOwner() {
        UUID id = UUID.randomUUID();
        createUser(id, "itaudit", "reader");
        String session = login("itaudit", "test-password", 200).read("$.data.refreshToken");
        assertThat(jdbc.queryForObject("select created_by from account_session where account_id = ?", String.class, id))
                .isEqualTo(id.toString());
        jdbc.update("update account_session set updated_by = null where account_id = ?", id);
        String admin = login("itadmin", "test-password", 200).read("$.data.accessToken");
        request(POST, REFRESH, admin, """
                {"refreshToken":"%s"}
                """.formatted(session), 200);
        assertThat(jdbc.queryForObject("select updated_by from account_session where account_id = ?", String.class, id))
                .isEqualTo(id.toString());
    }

    @Test
    void forceLogoutReturnsFalseForAnActiveAccount() {
        String token = login("itreader", "test-password", 200).read("$.data.accessToken");
        DocumentContext response = request(GET, "/Identity/ForceLogout", token, null, 200);
        assertThat(response.read("$.data", Boolean.class)).isFalse();
    }

    @Test
    void googleLoginIssuesCurrentTokenVersionForNewAndReturningAccount() {
        jdbc.update("update app set google_client_id = 'test-client', google_client_secret = 'test-secret' where id = ?", appId);
        when(googleOAuthClient.exchangeCodeForUserInfo(
                "test-client", "test-secret", "test-code", "https://example.test/callback"))
                .thenReturn(new GoogleOAuthClient.GoogleUserInfo("google@example.test", "Google User", null));

        DocumentContext tokens = request(POST, "/Identity/Login/Google/WithAccess", null, """
                {"appCode":"IDENTITY","code":"test-code","redirectUri":"https://example.test/callback"}
                """, 200);
        UUID session = UUID.fromString(tokens.read("$.data.refreshToken"));
        UUID owner = jdbc.queryForObject("select account_id from account_session where id = ? and app_id = ?",
                UUID.class, session, appId);
        assertTokenVersion(tokens, owner, 0);

        jdbc.update("update account set token_version = 3 where id = ?", owner);
        when(googleOAuthClient.exchangeCodeForUserInfo(
                "test-client", "test-secret", "next-code", "https://example.test/callback"))
                .thenReturn(new GoogleOAuthClient.GoogleUserInfo("google@example.test", "Google User", null));
        DocumentContext returning = request(POST, "/Identity/Login/Google/WithAccess", null, """
                {"appCode":"IDENTITY","code":"next-code","redirectUri":"https://example.test/callback"}
                """, 200);
        assertTokenVersion(returning, owner, 3);
    }

    @Test
    void googleAuthorizationUrlUsesPersistedState() {
        jdbc.update("update app set google_client_id = 'test-client' where id = ?", appId);
        String url = request(POST, "/Identity/Auth/Google", null, """
                {"appCode":"IDENTITY","redirectUri":"https://example.test/callback"}
                """, 200).read("$.data.url");
        UUID state = jdbc.queryForObject("""
                select state from app_google_state
                where app_id = ? and redirect_uri = 'https://example.test/callback' and expired_at > now()
                """, UUID.class, appId);
        assertThat(jdbc.queryForObject("select created_by from app_google_state where state = ?", String.class, state))
                .isEqualTo("SYSTEM");
        assertThat(url).contains("&state=" + state);
    }

    @Test
    void adminRequiresAuthentication() {
        securityError(GET, APPS + "/All", null, null, 401);
    }

    @Test
    void adminRequiresAdminAuthority() {
        String token = login("itreader", "test-password", 200).read("$.data.accessToken");
        securityError(GET, APPS + "/All", token, null, 403);
    }

    @Test
    void invalidCredentialsPayloadReturnsFieldErrorsWithoutValues() {
        var error = request(POST, "/Identity/Login/Password", null, """
                {"password":"private-input"}
                """, 400);
        assertError(error, "VALIDATION_ERROR");
        assertThat(error.read("$.data[0].field", String.class)).isEqualTo("username");
        assertThat(error.read("$.data[0].message", String.class)).isEqualTo("Username required");
        assertThat(error.jsonString()).doesNotContain("private-input");
    }

    @Test
    void malformedJsonReturnsSafeBadRequest() {
        var error = request(POST, "/Identity/Login/Password", null, "{", 400);
        assertError(error, "INVALID_REQUEST_BODY");
        assertThat(error.jsonString()).doesNotContain("Exception", "stackTrace");
    }

    @Test
    void duplicateUsernameReturnsBusinessError() {
        String admin = login("itadmin", "test-password", 200).read("$.data.accessToken");
        var error = request(POST, "/Admin/Account", admin, """
                {"name":"duplicate","userName":"itadmin","password":"test-password"}
                """, 400);
        assertError(error, "AUTH_FIELD_EXISTS");
        assertThat(error.jsonString()).doesNotContain("itadmin", "test-password");
    }

    @Test
    void permissionAndRoleListsRequireValidIdentityAdminTokens() {
        String admin = login("itadmin", "test-password", 200).read("$.data.accessToken");
        String reader = login("itreader", "test-password", 200).read("$.data.accessToken");
        String expired = signedAdminToken("IDENTITY", identityKey, -300);
        String wrongKey = signedAdminToken("IDENTITY", KEY, 300);
        for (String path : List.of("/AppPermission/All?appCode=IDENTITY", "/AppRole/All?appCode=IDENTITY")) {
            request(GET, path, admin, null, 200);
            securityError(GET, path, null, null, 401);
            securityError(GET, path, expired, null, 401);
            securityError(GET, path, wrongKey, null, 401);
            securityError(GET, path, reader, null, 403);
        }
    }

    @Test
    void validBearerCannotReplacePasswordOrSetupSecret() {
        String admin = login("itadmin", "test-password", 200).read("$.data.accessToken");
        assertThat(setup(null, admin)).isEqualTo(403);
        createUser(UUID.randomUUID(), "itbearer", "reader");
        assertError(request(POST, "/Identity/Login/Password", admin, """
                {"username":"itbearer","password":"wrong","appCode":"IDENTITY"}
                """, 401), "AUTHENTICATION_FAILED");
    }

    @Test
    void revokedSessionCannotRefreshEvenWithAnUnexpiredBearer() {
        UUID id = UUID.randomUUID();
        createUser(id, "itrevoked", "reader");
        var tokens = login("itrevoked", "test-password", 200);
        String jwt = tokens.read("$.data.accessToken");
        String session = tokens.read("$.data.refreshToken");
        String admin = login("itadmin", "test-password", 200).read("$.data.accessToken");
        requestWithNullData(PUT, "/Admin/Account/" + id + "/ForceLogout", admin, null);
        assertThat(requiresLogout(tokens)).isTrue();
        assertError(request(POST, REFRESH, jwt, """
                {"refreshToken":"%s"}
                """.formatted(session), 401), "SESSION_INVALID");
    }

    @Test
    void expiredBearerIsIgnoredOnlyOnPublicLoginAndRefresh() {
        String expired = signedAdminToken("IDENTITY", identityKey, -300);
        securityError(GET, APPS + "/All", expired, null, 401);
        securityError(GET, FORCE_LOGOUT, expired, null, 401);
        String session = request(POST, "/Identity/Login/Password", expired, """
                {"username":"itadmin","password":"test-password","appCode":"IDENTITY"}
                """, 200).read("$.data.refreshToken");
        String refreshed = request(POST, REFRESH, expired, """
                {"refreshToken":"%s"}
                """.formatted(session), 200).read("$.data.accessToken");
        assertAdminToken(refreshed);
    }

    @Test
    void rejectsInvalidSignaturesUnknownIssuersAndMissingBearer() {
        String wrongKey = signedAdminToken("IDENTITY", KEY, 300);
        securityError(GET, APPS + "/All", wrongKey, null, 401);
        securityError(GET, FORCE_LOGOUT, wrongKey, null, 401);
        securityError(GET, FORCE_LOGOUT, signedAdminToken("UNKNOWN", KEY, 300), null, 401);
        securityError(GET, FORCE_LOGOUT, null, null, 401);
    }

    @Test
    void deniesUnlistedPathsAndWrongMethodsEvenForAdmin() {
        String token = login("itadmin", "test-password", 200).read("$.data.accessToken");
        securityError(GET, "/Identity/Login/Password", token, null, 403);
        securityError(POST, FORCE_LOGOUT, token, null, 403);
        securityError(GET, "/Internal/Unlisted", token, null, 403);
    }

    @Test
    void adminReloadsIdentityKeyAndRequiresAnActiveIdentityApp() {
        String path = APPS + "/All";
        String oldToken = login("itadmin", "test-password", 200).read("$.data.accessToken");
        String rotated = RandomHelper.generateSecretKey(64);
        try {
            jdbc.update("update app set signing_key = ? where id = ?", rotated, appId);
            securityError(GET, path, oldToken, null, 401);
            String token = signedAdminToken("IDENTITY", rotated, 300);
            request(GET, path, token, null, 200);
            jdbc.update("update app set deleted_at = now() where id = ?", appId);
            securityError(GET, path, token, null, 401);
        } finally {
            jdbc.update("update app set signing_key = ?, deleted_at = null where id = ?", identityKey, appId);
        }
    }

    @Test
    void forceLogoutReloadsAppAfterKeyRotationAndSoftDelete() {
        String admin = login("itadmin", "test-password", 200).read("$.data.accessToken");
        String firstKey = RandomHelper.generateSecretKey(64);
        UUID id = createAppWithAdminAccess(admin, "ROTATION", firstKey);
        String first = signedAdminToken("ROTATION", firstKey, 300);
        request(GET, FORCE_LOGOUT, first, null, 200);

        String nextKey = RandomHelper.generateSecretKey(64);
        jdbc.update("update app set signing_key = ? where id = ?", nextKey, id);
        securityError(GET, FORCE_LOGOUT, first, null, 401);
        String next = signedAdminToken("ROTATION", nextKey, 300);
        request(GET, FORCE_LOGOUT, next, null, 200);
        jdbc.update("update app set deleted_at = now() where id = ?", id);
        securityError(GET, FORCE_LOGOUT, next, null, 401);
    }

    @Test
    void refreshWaitsForForceLogoutThenRejectsTheDeletedSession(@Autowired AccountLogoutService logout)
            throws Exception {
        UUID id = UUID.randomUUID();
        createUser(id, "itlogoutfirst", "reader");
        String session = login("itlogoutfirst", "test-password", 200).read("$.data.refreshToken");

        raceOnAccountLock(() -> {
            auditor.authenticated(adminId);
            logout.createForceLogout(id);
            return null;
        }, () -> assertError(refresh(session, 401), "SESSION_INVALID"));

        assertThat(tokenVersion(id)).isOne();
        assertError(refresh(session, 401), "SESSION_INVALID");
    }

    @Test
    void forceLogoutWaitsForRefreshThenRevokesTheRefreshedToken(@Autowired IdentityService identity)
            throws Exception {
        UUID id = UUID.randomUUID();
        createUser(id, "itrefreshfirst", "reader");
        String admin = login("itadmin", "test-password", 200).read("$.data.accessToken");
        String session = login("itrefreshfirst", "test-password", 200).read("$.data.refreshToken");
        var input = new RefreshTokenRequest();
        input.setRefreshToken(session);

        String refreshed = raceOnAccountLock(() -> identity.refreshToken(input).getAccessToken(),
                () -> requestWithNullData(PUT, "/Admin/Account/" + id + "/ForceLogout", admin, null));

        Claims claims = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(identityKey.getBytes(StandardCharsets.UTF_8)))
                .build().parseSignedClaims(refreshed).getPayload();
        assertThat(claims.get("tokenVersion", Long.class)).isZero();
        assertThat(tokenVersion(id)).isOne();
        assertThat(request(GET, FORCE_LOGOUT, refreshed, null, 200).read("$.data", Boolean.class)).isTrue();
        assertError(refresh(session, 401), "SESSION_INVALID");
    }

    private <T> T raceOnAccountLock(Supplier<T> first, Runnable second) throws Exception {
        record Race<T>(T value, Future<?> waiting) {}
        try (var executor = Executors.newSingleThreadExecutor()) {
            var result = transactions.execute(status -> {
                // Keep the service transaction open until PostgreSQL confirms the HTTP request is waiting.
                T value = first.get();
                int holder = jdbc.queryForObject("select pg_backend_pid()", Integer.class);
                var waiting = executor.submit(second);
                await().atMost(10, TimeUnit.SECONDS).until(() -> jdbc.queryForObject("""
                        select exists (
                            select 1 from pg_stat_activity
                            where ? = any(pg_blocking_pids(pid))
                              and query ilike '%from account %'
                              and query ilike '%for %update%'
                        )
                        """, Boolean.class, holder));
                return new Race<>(value, waiting);
            });
            result.waiting().get(10, TimeUnit.SECONDS);
            return result.value();
        }
    }

    @Test
    void forceLogoutRevokesBothAppsAndIncrementsOnlyTheTargetAccountOnEveryCall() {
        var adminLogin = login("itadmin", "test-password", 200);
        String admin = adminLogin.read("$.data.accessToken");
        long adminVersion = tokenVersion(adminId);
        UUID id = UUID.randomUUID();
        createUser(id, "itmulti", "reader");
        jdbc.update("update account set token_version = 7 where id = ?", id);
        grantSecondAppAccess(admin, id, "REVOKE");
        String first = login("itmulti", "test-password", 200).read("$.data.refreshToken");
        String second = request(POST, "/Identity/Login/Password", null, """
                {"username":"itmulti","password":"test-password","appCode":"REVOKE"}
                """, 200).read("$.data.refreshToken");
        assertThat(second).isNotEqualTo(first);

        String path = "/Admin/Account/" + id + "/ForceLogout";
        requestWithNullData(PUT, path, admin, null);
        assertThat(tokenVersion(id)).isEqualTo(8);
        assertThat(jdbc.queryForObject("select count(*) from account_session where account_id = ?",
                Long.class, id)).isZero();
        assertError(refresh(first, 401), "SESSION_INVALID");
        assertError(refresh(second, 401), "SESSION_INVALID");

        requestWithNullData(PUT, path, admin, null);
        assertThat(tokenVersion(id)).isEqualTo(9);
        assertThat(tokenVersion(adminId)).isEqualTo(adminVersion);
        refresh(adminLogin.read("$.data.refreshToken"), 200);
    }

    @Test
    void signingBackIntoOneAppDoesNotClearForceLogoutForEitherDevice() {
        String admin = login("itadmin", "test-password", 200).read("$.data.accessToken");
        UUID id = UUID.randomUUID();
        createUser(id, "itrelogin", "reader");
        grantSecondAppAccess(admin, id, "RELOGIN");
        String secondLogin = """
                {"username":"itrelogin","password":"test-password","appCode":"RELOGIN"}
                """;
        var first = login("itrelogin", "test-password", 200);
        var second = request(POST, "/Identity/Login/Password", null, secondLogin, 200);
        assertThat(requiresLogout(first)).isFalse();
        assertThat(requiresLogout(second)).isFalse();

        requestWithNullData(PUT, "/Admin/Account/" + id + "/ForceLogout", admin, null);
        assertThat(requiresLogout(first)).isTrue();
        var firstAgain = login("itrelogin", "test-password", 200);
        assertTokenVersion(firstAgain, id, 1);
        assertThat(requiresLogout(firstAgain)).isFalse();

        // Device B checks for the first time only after A has signed back in.
        assertThat(requiresLogout(second)).isTrue();
        var secondAgain = request(POST, "/Identity/Login/Password", null, secondLogin, 200);
        assertThat(requiresLogout(secondAgain)).isFalse();
        assertThat(requiresLogout(first)).isTrue();
        assertThat(requiresLogout(second)).isTrue();
        assertError(refresh(first.read("$.data.refreshToken"), 401), "SESSION_INVALID");
        assertError(refresh(second.read("$.data.refreshToken"), 401), "SESSION_INVALID");
        assertThat(requiresLogout(refresh(firstAgain.read("$.data.refreshToken"), 200))).isFalse();
        assertThat(requiresLogout(refresh(secondAgain.read("$.data.refreshToken"), 200))).isFalse();
        assertThat(tokenVersion(id)).isEqualTo(1);
    }

    private boolean requiresLogout(DocumentContext tokens) {
        String jwt = tokens.read("$.data.accessToken");
        return request(GET, FORCE_LOGOUT, jwt, null, 200).read("$.data", Boolean.class);
    }

    private void grantSecondAppAccess(String admin, UUID id, String appCode) {
        String otherAppId = request(POST, APPS, admin, """
                {"code":"%s","name":"%s","signingKey":"%s"}
                """.formatted(appCode, appCode, RandomHelper.generateSecretKey(64)), 200).read("$.data");
        jdbc.update("""
                insert into app_access (id, account_id, app_id, scope, created_at, updated_at)
                values (?, ?, ?, 'reader', now(), now())
                """, UUID.randomUUID(), id, UUID.fromString(otherAppId));
    }

    private long tokenVersion(UUID id) {
        return jdbc.queryForObject("select token_version from account where id = ?", Long.class, id);
    }

    @Test
    void forceLogoutRejectsUnknownAndSoftDeletedAccounts() {
        String admin = login("itadmin", "test-password", 200).read("$.data.accessToken");
        UUID deleted = UUID.randomUUID();
        createUser(deleted, "itdeletedlogout", "reader");
        jdbc.update("update account set deleted_at = now() where id = ?", deleted);
        for (UUID id : List.of(UUID.randomUUID(), deleted)) {
            assertError(request(PUT, "/Admin/Account/" + id + "/ForceLogout", admin, null, 404),
                    "RESOURCE_NOT_FOUND");
        }
        assertThat(tokenVersion(deleted)).isZero();
    }

    @Test
    void forceLogoutRollsBackWhenSessionRevocationFails() {
        String admin = login("itadmin", "test-password", 200).read("$.data.accessToken");
        UUID id = UUID.randomUUID();
        createUser(id, "itrollback", "reader");
        jdbc.update("update account set token_version = 7 where id = ?", id);
        String session = login("itrollback", "test-password", 200).read("$.data.refreshToken");

        // PostgreSQL sequence updates survive rollback, so we can verify the version seen before failure.
        jdbc.execute("create sequence logout_version_seen");
        try {
            jdbc.execute("""
                    create function fail_session_delete() returns trigger language plpgsql as $$
                    begin
                        perform setval('logout_version_seen', token_version) from account where id = old.account_id;
                        raise exception 'simulated session revocation failure';
                    end; $$
                    """);
            jdbc.execute("""
                    create constraint trigger fail_logout after delete on account_session
                    deferrable initially deferred for each row when (old.account_id = '%s')
                    execute function fail_session_delete()
                    """.formatted(id));
            assertError(request(PUT, "/Admin/Account/" + id + "/ForceLogout", admin, null, 500),
                    "INTERNAL_ERROR");
            assertThat(jdbc.queryForObject("select last_value from logout_version_seen", Long.class)).isEqualTo(8L);
        } finally {
            jdbc.execute("drop trigger if exists fail_logout on account_session");
            jdbc.execute("drop function if exists fail_session_delete()");
            jdbc.execute("drop sequence logout_version_seen");
        }
        assertThat(tokenVersion(id)).isEqualTo(7);
        assertTokenVersion(refresh(session, 200), id, 7);
    }

    @Test
    void forceLogoutChecksOnlyTheAccountInTheJwt() {
        UUID id = UUID.randomUUID();
        createUser(id, "itlogout", "reader");
        String owner = login("itlogout", "test-password", 200).read("$.data.accessToken");
        String admin = login("itadmin", "test-password", 200).read("$.data.accessToken");
        requestWithNullData(PUT, "/Admin/Account/" + id + "/ForceLogout", admin, null);
        assertThat(request(GET, FORCE_LOGOUT, admin, null, 200).read("$.data", Boolean.class)).isFalse();
        assertThat(request(GET, FORCE_LOGOUT, owner, null, 200).read("$.data", Boolean.class)).isTrue();
        assertThat(request(GET, FORCE_LOGOUT, owner, null, 200).read("$.data", Boolean.class)).isTrue();

        String next = login("itlogout", "test-password", 200).read("$.data.accessToken");
        assertThat(request(GET, FORCE_LOGOUT, next, null, 200).read("$.data", Boolean.class)).isFalse();
        assertThat(request(GET, FORCE_LOGOUT, owner, null, 200).read("$.data", Boolean.class)).isTrue();
    }

    @Test
    void forceLogoutReturnsTrueForDeletedOrMissingAccountAndFutureVersion() {
        UUID id = UUID.randomUUID();
        createUser(id, "itgone", "reader");
        String token = login("itgone", "test-password", 200).read("$.data.accessToken");
        jdbc.update("update account set deleted_at = now() where id = ?", id);
        assertThat(request(GET, FORCE_LOGOUT, token, null, 200).read("$.data", Boolean.class)).isTrue();
        String missing = signedToken("IDENTITY", identityKey, 300, UUID.randomUUID(), 0);
        String future = signedToken("IDENTITY", identityKey, 300, adminId, tokenVersion(adminId) + 1);
        for (String jwt : List.of(missing, future)) {
            assertThat(request(GET, FORCE_LOGOUT, jwt, null, 200).read("$.data", Boolean.class)).isTrue();
        }
    }

    @Test
    void bothProtectedChainsRejectMissingOrInvalidTokenVersion() {
        for (Object value : new Object[]{null, -1, "7", 1.5, true}) {
            String token = signedToken("IDENTITY", identityKey, 300, adminId, value);
            securityError(GET, FORCE_LOGOUT, token, null, 401);
            securityError(GET, APPS + "/All", token, null, 401);
        }
    }

    private String signedAdminToken(String issuer, String key, int expiresInSeconds) {
        return signedToken(issuer, key, expiresInSeconds, adminId, 0);
    }

    private String signedToken(String issuer, String key, int expiresInSeconds, UUID id, Object version) {
        return Jwts.builder().issuer(issuer).claim("id", id.toString()).claim("scope", "admin")
                .claim("tokenVersion", version)
                .expiration(Date.from(Instant.now().plusSeconds(expiresInSeconds)))
                .signWith(Keys.hmacShaKeyFor(key.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS512)
                .compact();
    }

    private List<String> appNames(String token, UUID id) {
        DocumentContext apps = request(GET, APPS + "/All", token, null, 200);
        assertThat(apps.jsonString()).doesNotContain("signingKey", "googleClientSecret", KEY);
        return apps.read("$.data[?(@.id == '" + id + "')].name");
    }

    private DocumentContext login(String username, String password, int status) {
        return request(POST, "/Identity/Login/Password", null, """
                {"username":"%s","password":"%s","appCode":"IDENTITY"}
                """.formatted(username, password), status);
    }

    private DocumentContext refresh(String session, int status) {
        return request(POST, REFRESH, null, """
                {"refreshToken":"%s"}
                """.formatted(session), status);
    }

    private void requestWithNullData(HttpMethod method, String path, String token, String body) {
        Map<String, Object> envelope = request(method, path, token, body, 200).json();
        assertThat(envelope).as("%s %s", method, path).containsEntry("data", null);
    }

    private ResponseEntity<String> exchange(HttpMethod method, String path, String token, String body, int status) {
        var request = client.method(method).uri(path);
        if (token != null) request.headers(headers -> headers.setBearerAuth(token));
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).body(body);
        var response = request.retrieve().toEntity(String.class);
        assertThat(response.getStatusCode().value()).as("%s %s", method, path).isEqualTo(status);
        assertThat(response.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_JSON)).isTrue();
        assertThat(response.getHeaders().getOrEmpty(HttpHeaders.SET_COOKIE))
                .noneMatch(cookie -> cookie.startsWith("JSESSIONID="));
        return response;
    }

    private void securityError(HttpMethod method, String path, String token, String body, int status) {
        var response = exchange(method, path, token, body, status);
        var challenge = response.getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE);
        assertThat(challenge).startsWith("Bearer");
        if (token == null) {
            assertThat(challenge).doesNotContain("error=");
        } else {
            assertThat(challenge).contains(status == 403 ? "error=\"insufficient_scope\"" : "error=\"invalid_token\"");
        }
        DocumentContext json = JsonPath.parse(response.getBody());
        assertErrorEnvelope(json, status);
        assertError(json, status == 403 ? "FORBIDDEN" : token == null ? "UNAUTHORIZED" : "INVALID_TOKEN");
    }

    private DocumentContext request(HttpMethod method, String path, String token, String body, int status) {
        DocumentContext json = JsonPath.parse(exchange(method, path, token, body, status).getBody());
        Map<String, Object> envelope = json.json();
        if (status == 200) {
            assertThat(envelope).containsOnlyKeys("meta", "data");
            Map<String, Object> meta = json.read("$.meta");
            assertThat(meta).containsEntry("success", true)
                    .containsEntry("code", "SUCCESS")
                    .doesNotContainKeys("status", "traceId");
            assertThat(json.read("$.meta.message", String.class)).isNotBlank();
            assertThat(json.read("$.meta.timestamp", String.class)).isNotBlank();
        } else {
            assertErrorEnvelope(json, status);
        }
        return json;
    }

    private void assertAdminToken(String token) {
        Claims claims = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(identityKey.getBytes(StandardCharsets.UTF_8)))
                .build().parseSignedClaims(token).getPayload();
        assertThat(claims.getIssuer()).isEqualTo("IDENTITY");
        assertThat(claims.get("id")).isEqualTo(adminId.toString());
        assertThat(claims.get("scope")).isEqualTo("admin");
        assertThat(claims.getExpiration()).isNotNull();
    }

    private void assertErrorEnvelope(DocumentContext response, int status) {
        Map<String, Object> envelope = response.json();
        assertThat(envelope).containsOnlyKeys("meta", "data");
        Map<String, Object> meta = response.read("$.meta");
        assertThat(meta).containsEntry("success", false).containsEntry("status", status);
        assertThat(response.read("$.meta.timestamp", String.class)).isNotBlank();
        assertThat(response.read("$.meta.message", String.class)).isNotBlank();
        if (!"VALIDATION_ERROR".equals(meta.get("code"))) {
            assertThat(envelope).containsEntry("data", null);
        }
    }

    private void assertError(DocumentContext response, String code) {
        assertThat(response.read("$.meta.code", String.class)).isEqualTo(code);
    }
}
