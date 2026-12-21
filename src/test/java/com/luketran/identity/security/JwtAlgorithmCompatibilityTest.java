package com.luketran.identity.security;

import com.luketran.identity.entity.Account;
import com.luketran.identity.entity.App;
import com.luketran.identity.helper.RandomHelper;
import com.luketran.identity.service.impl.TokenServiceImpl;
import io.jsonwebtoken.security.WeakKeyException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.spec.SecretKeySpec;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAlgorithmCompatibilityTest {
    private static final String ISSUER = "HANTRAN_SAMPLE";
    private final UUID accountId = UUID.randomUUID();

    @ParameterizedTest(name = "{0} UTF-8 bytes -> {1}")
    @CsvSource({
            "32, HS256", "47, HS256",
            "48, HS384", "63, HS384",
            "64, HS512", "128, HS512"
    })
    void nimbusVerifiesJjwtTokensWithExpectedAlgorithm(int bytes, String algorithm) {
        String key = RandomHelper.generateSecretKey(bytes);
        assertThat(key.getBytes(UTF_8)).hasSize(bytes);
        var jwt = decoder(key, algorithm, ISSUER).decode(issue(key));

        assertThat(jwt.getHeaders().get("alg")).isEqualTo(algorithm);
        assertThat(jwt.getClaimAsString("id")).isEqualTo(accountId.toString());
        assertThat(jwt.getClaimAsString("scope")).isEqualTo("greeting.read");
        assertThat(jwt.getExpiresAt()).isNotNull();
    }

    @Test
    void issuerRejectsKeysShorterThan32Bytes() {
        assertThatThrownBy(() -> issue(RandomHelper.generateSecretKey(31)))
                .isInstanceOf(WeakKeyException.class);
    }

    @Test
    void decoderRejectsWrongAlgorithmEvenWithSameKeyBytes() {
        String key = RandomHelper.generateSecretKey(128);
        String token = issue(key);
        assertThatThrownBy(() -> decoder(key, "HS256", ISSUER).decode(token))
                .isInstanceOf(BadJwtException.class);
    }

    @Test
    void hs512RejectsWrongSigningKey() {
        String token = issue(RandomHelper.generateSecretKey(128));
        var decoder = decoder(RandomHelper.generateSecretKey(128), "HS512", ISSUER);
        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(BadJwtException.class);
    }

    @Test
    void hs512RejectsWrongIssuerEvenWithSameKey() {
        String key = RandomHelper.generateSecretKey(128);
        String token = issue(key);
        assertThatThrownBy(() -> decoder(key, "HS512", "IDENTITY").decode(token))
                .isInstanceOf(BadJwtException.class);
    }

    private String issue(String key) {
        var app = new App();
        app.setCode(ISSUER);
        app.setSigningKey(key);
        app.setTokenLifetimeMinutes(15);
        var account = mock(Account.class);
        when(account.getId()).thenReturn(accountId);
        when(account.getName()).thenReturn("Lab");
        return new TokenServiceImpl().generateAccessToken(account, app, null, "greeting.read");
    }

    private NimbusJwtDecoder decoder(String key, String algorithm, String issuer) {
        var secret = new SecretKeySpec(key.getBytes(UTF_8), "HmacSHA" + algorithm.substring(2));
        var decoder = NimbusJwtDecoder.withSecretKey(secret).macAlgorithm(MacAlgorithm.from(algorithm)).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }
}
