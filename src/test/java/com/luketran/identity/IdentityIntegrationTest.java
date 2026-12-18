package com.luketran.identity;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.luketran.identity.config.IdentityAuditor;
import com.luketran.identity.helper.PasswordHelper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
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
    private static final String REFRESH = "/Identity/RefreshToken";

    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transactions;
    @Autowired IdentityAuditor auditor;
    @LocalServerPort int port;

    private RestClient client;
    private UUID appId;
    private UUID adminId;
    private String identityKey;
    private static final String SETUP_SECRET = "integration-only";

    @BeforeAll
    void initializeIdentity() throws Exception {
        client = RestClient.builder().baseUrl("http://127.0.0.1:" + port)
                .defaultStatusHandler(status -> status.isError(), (request, response) -> {
                    // Assert the actual error status and JSON in each test.
                }).build();
        String docs = client.get().uri("/v3/api-docs").retrieve().body(String.class);
        assertThat(docs).contains("/Identity/Login/Password").doesNotContain("/Setup/Initialize", "/Identity/ResetPassword");
        assertThat(setup(null)).isEqualTo(403);
        assertThat(setup("incorrect")).isEqualTo(403);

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
        var request = client.post().uri("/Setup/Initialize").contentType(MediaType.APPLICATION_JSON);
        if (secret != null) request.header("X-Setup-Secret", secret);
        var response = request.body("""
                {"username":"itadmin","password":"test-password","email":"admin@example.test"}
                """).retrieve().toEntity(String.class);
        if (response.getBody() != null) {
            assertThat(response.getBody()).doesNotContain(SETUP_SECRET, "test-password", "signingKey");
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
    void adminCanCreateListUpdateAndSoftDeleteApp() {
        String token = login("itadmin", "test-password", 200).read("$.data.accessToken");
        DocumentContext created = request(POST, APPS, token, """
                {"code":"LAB","name":"Lab","signingKey":"%s","tokenLifetimeMinutes":10,"sessionLifetimeMinutes":60}
                """.formatted(KEY), 200);
        UUID id = UUID.fromString(created.read("$.data"));
        assertThat(appNames(token, id)).containsExactly("Lab");
        request(PUT, APPS + "/" + id, token, """
                {"name":"Lab updated"}
                """, 200);
        assertThat(appNames(token, id)).containsExactly("Lab updated");
        request(DELETE, APPS + "/" + id, token, null, 200);
        assertThat(appNames(token, id)).isEmpty();
        assertThat(jdbc.queryForObject("select deleted_at is not null and created_by = ? and updated_by = ? from app where id = ?",
                Boolean.class, adminId.toString(), adminId.toString(), id))
                .isTrue();
    }

    @Test
    void accountDetailsIncludeAuthAccessAndSessionWithoutSecrets() {
        String token = login("itadmin", "test-password", 200).read("$.data.accessToken");
        var details = request(GET, "/Admin/Account/" + adminId, token, null, 200);
        assertThat(details.<List<String>>read("$.data.authMethods[*].fieldValue")).containsExactlyInAnyOrder("itadmin", "admin@example.test");
        assertThat(details.read("$.data.appAccesses[0].appCode", String.class)).isEqualTo("IDENTITY");
        assertThat(details.read("$.data.sessions[0].appCode", String.class)).isEqualTo("IDENTITY");
        assertThat(details.jsonString()).doesNotContain("secretKey", "password", "signingKey", KEY);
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
        var access = request(GET, path, token, null, 200);
        assertThat(access.read("$.data.id", String.class)).isEqualTo(accessId);
        assertThat(access.jsonString()).doesNotContain("signingKey", "googleClientSecret", "password", KEY);

        String session = login("itmember", "test-password", 200).read("$.data.refreshToken");
        String logout = "/Admin/Account/" + id + "/ForceLogout";
        request(PUT, logout, token, null, 200);
        assertThat(request(GET, logout, token, null, 200).read("$.data", Boolean.class)).isTrue();
        assertError(refresh(session, 401), "SESSION_INVALID");
        request(DELETE, "/Admin/AppAccess/" + accessId, token, null, 200);
        request(GET, path, token, null, 404);
        request(DELETE, "/Admin/Account/" + id, token, null, 200);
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
        request(POST, "/Admin/AppPermission/Setup", token, """
                {"appCode":"RBAC","permissions":[{"code":"read","name":"Read","includePermissionCodes":[]}]}
                """, 200);
        String permission = request(GET, "/Admin/AppPermission/All?appCode=RBAC", token, null, 200)
                .read("$.data[0].id");
        request(POST, "/Admin/AppPermission/Setup", token, """
                {"appCode":"RBAC","permissions":[{"id":"%s","code":"edit","name":"Edit"}]}
                """.formatted(UUID.randomUUID()), 404);
        assertThat(request(GET, "/Admin/AppPermission/All?appCode=RBAC", token, null, 200)
                .read("$.data[0].id", String.class)).isEqualTo(permission);
        String path = "/Admin/AppRole/" + role + "/Permission";
        String body = """
                {"permissionIds":["%s"]}
                """.formatted(permission);
        request(PUT, path, token, body, 200);
        request(PUT, path, token, body, 200);
        assertThat(jdbc.queryForList("select permission_id from app_role_permission where role_id = ?",
                UUID.class, UUID.fromString(role))).containsExactly(UUID.fromString(permission));
    }

    @Test
    void onlyAdminCanResetPassword() {
        UUID id = UUID.randomUUID();
        createUser(id, "itreset", "reader");
        String path = "/Identity/ResetPassword";
        request(POST, path, null, """
                {"appCode":"IDENTITY","email":"admin@example.test"}
                """, 401);
        request(PUT, path, null, "{}", 401);
        String admin = login("itadmin", "test-password", 200).read("$.data.accessToken");
        request(POST, path, admin, "{}", 403);
        request(PUT, "/Admin/Account/" + id + "/Password", admin, """
                {"newPassword":"changed-password"}
                """, 200);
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
        assertError(request(GET, APPS + "/All", null, null, 401), "UNAUTHORIZED");
    }

    @Test
    void adminRequiresAdminAuthority() {
        String token = login("itreader", "test-password", 200).read("$.data.accessToken");
        DocumentContext response = request(GET, APPS + "/All", token, null, 403);
        assertError(response, "FORBIDDEN");
        assertThat(response.read("$.error.message", String.class)).isEqualTo("Access denied");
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

    private DocumentContext request(HttpMethod method, String path, String token, String body, int status) {
        var request = client.method(method).uri(path);
        if (token != null) request.headers(headers -> headers.setBearerAuth(token));
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).body(body);
        var response = request.retrieve().toEntity(String.class);
        assertThat(response.getStatusCode().value()).as("%s %s", method, path).isEqualTo(status);
        assertThat(response.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_JSON)).isTrue();
        DocumentContext json = JsonPath.parse(response.getBody());
        assertThat(json.read("$.success", Boolean.class)).isEqualTo(status == 200);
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

    private void assertError(DocumentContext response, String code) {
        assertThat(response.read("$.error.code", String.class)).isEqualTo(code);
        assertThat(response.read("$.error.message", String.class)).isNotBlank();
    }
}
