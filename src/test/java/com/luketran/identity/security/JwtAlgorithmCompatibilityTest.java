package com.luketran.identity.security;

import com.luketran.identity.entity.Account;
import com.luketran.identity.entity.App;
import com.luketran.identity.helper.RandomHelper;
import com.luketran.identity.service.impl.TokenServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.spec.SecretKeySpec;
import java.util.UUID;
import java.util.stream.Stream;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAlgorithmCompatibilityTest {
    private static final String ISSUER = "HANTRAN_SAMPLE";
    private final UUID accountId = UUID.randomUUID();

    @ParameterizedTest
    @ValueSource(ints = {64, 128})
    void nimbusVerifiesHs512Tokens(int bytes) {
        String key = RandomHelper.generateSecretKey(bytes);
        assertThat(key.getBytes(UTF_8)).hasSize(bytes);
        var jwt = decoder(key, "HS512", ISSUER).decode(issue(key));

        assertThat(jwt.getHeaders().get("alg")).isEqualTo("HS512");
        assertThat(jwt.getClaimAsString("id")).isEqualTo(accountId.toString());
        assertThat(jwt.getClaimAsString("scope")).isEqualTo("greeting.read");
        assertThat(jwt.getExpiresAt()).isNotNull();
    }

    @Test
    void issuerUsesUtf8BytesForMultibyteKeys() {
        String key = "é".repeat(32);
        var jwt = decoder(key, "HS512", ISSUER).decode(issue(key));
        assertThat(jwt.getHeaders().get("alg")).isEqualTo("HS512");
    }

    @ParameterizedTest
    @ValueSource(ints = {31, 32, 47, 48, 63})
    void issuerRejectsKeysShorterThan64Bytes(int bytes) {
        String key = RandomHelper.generateSecretKey(bytes);
        assertThatThrownBy(() -> issue(key))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining(key);
    }

    static Stream<String> missingOrBlankKeys() {
        return Stream.of(null, "", " ".repeat(64));
    }

    @ParameterizedTest
    @MethodSource("missingOrBlankKeys")
    void issuerRejectsMissingOrBlankKeys(String key) {
        assertThatThrownBy(() -> issue(key)).isInstanceOf(IllegalStateException.class);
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
