package com.luketran.identity.security;

import com.luketran.identity.config.IdentityProperties;
import com.luketran.identity.entity.App;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

import java.time.Duration;
import java.util.UUID;

@Component
public class AppJwtDecoderFactory {
    private final Duration clockSkew;

    public AppJwtDecoderFactory(IdentityProperties properties) {
        clockSkew = properties.getSecurity().getJwt().getClockSkew();
        Assert.isTrue(clockSkew != null && !clockSkew.isNegative(),
                "identity.security.jwt.clock-skew must be non-negative");
    }

    public JwtDecoder create(App app) {
        var key = SigningKeyPolicy.requireSigningKey(app.getSigningKey());
        var decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS512)
                .build();

        var timestamps = new JwtTimestampValidator(clockSkew);
        timestamps.setAllowEmptyExpiryClaim(false);
        decoder.setJwtValidator(JwtValidators.createDefaultWithValidators(
                timestamps,
                new JwtIssuerValidator(app.getCode()),
                new JwtClaimValidator<Object>("id", AppJwtDecoderFactory::isValidAccountId),
                new JwtClaimValidator<Object>("tokenVersion", AppJwtDecoderFactory::isValidTokenVersion)));
        return decoder;
    }

    private static boolean isValidTokenVersion(Object value) {
        return (value instanceof Long version && version >= 0)
                || (value instanceof Integer number && number >= 0);
    }

    private static boolean isValidAccountId(Object value) {
        if (!(value instanceof String id) || id.length() != 36) {
            return false;
        }
        try {
            return UUID.fromString(id).toString().equalsIgnoreCase(id);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
