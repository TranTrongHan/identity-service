package com.luketran.identity;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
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
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.config.name=identity-it",
        "server.address=127.0.0.1",
        "spring.datasource.url=jdbc:postgresql://127.0.0.1:${IDENTITY_IT_PORT}/identity_it",
        "spring.datasource.username=identity_it",
        "spring.datasource.password=${IDENTITY_IT_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.open-in-view=false",
        "spring.flyway.enabled=true"
})
@EnabledIfEnvironmentVariable(named = "IDENTITY_IT_PORT", matches = "[0-9]{4,5}")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class IdentityIntegrationTest {
    private static final String KEY = UUID.randomUUID().toString() + UUID.randomUUID();
    private static final String APPS = "/Admin/App";
    private static final String REFRESH = "/Identity/RefreshToken";

    @Autowired JdbcTemplate jdbc;
    @LocalServerPort int port;

    private RestClient client;
    private UUID appId;
    private final UUID adminId = UUID.randomUUID();

    @BeforeAll
    void seedIdentity() {
        client = RestClient.builder().baseUrl("http://127.0.0.1:" + port)
                .defaultStatusHandler(status -> status.isError(), (request, response) -> {
                    // Assert the actual error status and JSON in each test.
                }).build();
        // V2 seeds IDENTITY. Give it a fresh signing key in the disposable test database.
        appId = jdbc.queryForObject("""
                update app set signing_key = ?, token_lifetime_minutes = 15, session_lifetime_minutes = 60
                where code = 'IDENTITY' returning id
                """, UUID.class, KEY);
        createUser(adminId, "itadmin", "admin");
        createUser(UUID.randomUUID(), "itreader", "reader");
    }

    private void createUser(UUID id, String username, String scope) {
        jdbc.update("""
                insert into account (id, name, secret_key, password, wrong_login_count, created_at)
                values (?, ?, 'test', ?, 0, now())
                """, id, username, PasswordHelper.hashPassword("test-password", "test"));
        jdbc.update("""
                insert into account_auth (id, account_id, field_type, field_value, created_at)
                values (?, ?, 1, ?, now())
                """, UUID.randomUUID(), id, username);
        jdbc.update("""
                insert into app_access (id, account_id, app_id, scope, created_at)
                values (?, ?, ?, ?, now())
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
        assertError(login("itreader", "wrong", 401), "AUTHENTICATION_FAILED");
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
        assertThat(jdbc.queryForObject("select deleted_at is not null from app where id = ?", Boolean.class, id))
                .isTrue();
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
        Claims claims = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(KEY.getBytes(StandardCharsets.UTF_8)))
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
