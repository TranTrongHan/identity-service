package com.luketran.identity.security;

import com.luketran.identity.config.IdentityProperties;
import com.luketran.identity.entity.App;
import com.luketran.identity.helper.RandomHelper;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AppJwtDecoderFactoryTest {
    private final App app = app("IDENTITY");
    private final String id = UUID.randomUUID().toString();
    private final Instant now = Instant.now();
    private final AppJwtDecoderFactory factory = new AppJwtDecoderFactory(new IdentityProperties());

    @Test
    void acceptsTokensWithoutNbfOrAdminScopeForEachApp() {
        var sample = app("HANTRAN_SAMPLE");
        var identityDecoder = factory.create(app);
        var sampleDecoder = factory.create(sample);
        var token = sign(claims(sample), sample);
        assertThat(sampleDecoder.decode(token).getClaimAsString("id")).isEqualTo(id);
        assertThat(identityDecoder.decode(sign(claims(app), app)).getClaimAsString("iss")).isEqualTo("IDENTITY");
        assertThatThrownBy(() -> identityDecoder.decode(token)).isInstanceOf(BadJwtException.class);
    }

    @Test
    void rejectsWrongKeyWithCorrectIssuer() {
        var token = sign(claims(app), app("IDENTITY"));
        assertThatThrownBy(() -> factory.create(app).decode(token)).isInstanceOf(BadJwtException.class);
    }

    @Test
    void rejectsHs256WithSameKeyBytes() {
        var key = new SecretKeySpec(app.getSigningKey().getBytes(UTF_8), "HmacSHA256");
        var token = claims(app).signWith(key, Jwts.SIG.HS256).compact();
        assertThatThrownBy(() -> factory.create(app).decode(token)).isInstanceOf(BadJwtException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"HANTRAN_SAMPLE", "identity"})
    void rejectsMissingOrWrongIssuerWithCorrectKey(String issuer) {
        reject(claims(app).issuer(issuer));
    }

    @Test
    void rejectsMissingExpiration() {
        reject(claims(app).expiration(null));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "hello", "1-1-1-1-1", "z0000000-0000-0000-0000-000000000000"})
    void rejectsMissingOrMalformedAccountId(String value) {
        reject(claims(app).claim("id", value));
    }

    @Test
    void rejectsNumericAccountId() {
        reject(claims(app).claim("id", 123));
    }

    @Test
    void rejectsMissingNegativeAndNonIntegerTokenVersions() {
        for (Object value : new Object[]{null, -1, "7", 1.5, true}) {
            reject(claims(app).claim("tokenVersion", value));
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 7, Long.MAX_VALUE})
    void acceptsNonNegativeLongTokenVersions(long version) {
        var jwt = factory.create(app).decode(sign(claims(app).claim("tokenVersion", version), app));
        assertThat(jwt.<Number>getClaim("tokenVersion").longValue()).isEqualTo(version);
    }

    @Test
    void rejectsTimestampsBeyondDefaultSkew() {
        reject(claims(app).expiration(Date.from(now.minusSeconds(90))));
        reject(claims(app).notBefore(Date.from(now.plusSeconds(90))));
    }

    @Test
    void defaultAllowsThirtySecondsOfDriftButZeroSkewDoesNot() {
        var strict = configuredFactory("0s").create(app);
        var decoder = factory.create(app);
        var expired = sign(claims(app).expiration(Date.from(now.minusSeconds(30))), app);
        var early = sign(claims(app).notBefore(Date.from(now.plusSeconds(30))), app);
        for (var token : new String[]{expired, early}) {
            assertThat(decoder.decode(token)).isNotNull();
            assertThatThrownBy(() -> strict.decode(token)).isInstanceOf(JwtValidationException.class);
        }
    }

    @Test
    void longerSkewReplacesDefaultTimestampValidator() {
        var token = sign(claims(app).expiration(Date.from(now.minusSeconds(90))), app);
        assertThat(configuredFactory("2m").create(app).decode(token)).isNotNull();
    }

    @Test
    void rejectsNegativeSkew() {
        assertThatThrownBy(() -> configuredFactory("-1s")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("clock-skew");
    }

    private AppJwtDecoderFactory configuredFactory(String skew) {
        var source = new MapConfigurationPropertySource(Map.of("identity.security.jwt.clock-skew", skew));
        return new AppJwtDecoderFactory(new Binder(source).bind("identity", IdentityProperties.class).get());
    }

    private void reject(JwtBuilder builder) {
        var token = sign(builder, app);
        assertThatThrownBy(() -> factory.create(app).decode(token)).isInstanceOf(JwtValidationException.class);
    }

    private JwtBuilder claims(App issuer) {
        return Jwts.builder().issuer(issuer.getCode()).claim("id", id)
                .claim("tokenVersion", 0)
                .expiration(Date.from(now.plusSeconds(300)));
    }

    private String sign(JwtBuilder builder, App issuer) {
        return builder.signWith(SigningKeyPolicy.requireSigningKey(issuer.getSigningKey()), Jwts.SIG.HS512)
                .compact();
    }

    private static App app(String code) {
        var app = new App();
        app.setCode(code);
        app.setSigningKey(RandomHelper.generateSecretKey(64));
        return app;
    }
}
