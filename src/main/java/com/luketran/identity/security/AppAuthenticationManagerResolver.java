package com.luketran.identity.security;

import com.luketran.identity.repository.AppRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class AppAuthenticationManagerResolver implements AuthenticationManagerResolver<String> {
    private final AppRepository appRepository;
    private final AppJwtDecoderFactory decoderFactory;
    private final JwtAuthenticationConverter jwtAuthenticationConverter;

    @Override
    public AuthenticationManager resolve(String issuer) {
        if (!StringUtils.hasText(issuer)) {
            return null;
        }

        // Re-read the active app on every resolution to honor soft deletes and key rotation.
        var app = appRepository.findByCodeAndDeletedAtIsNull(issuer).orElse(null);
        if (app == null) {
            return null;
        }

        var provider = new JwtAuthenticationProvider(decoderFactory.create(app));
        provider.setJwtAuthenticationConverter(jwtAuthenticationConverter);
        return new ProviderManager(provider);
    }
}
