package com.luketran.identity.security;

import com.luketran.identity.config.IdentityProperties;
import com.luketran.identity.entity.Account;
import com.luketran.identity.entity.App;
import com.luketran.identity.helper.RandomHelper;
import com.luketran.identity.repository.AppRepository;
import com.luketran.identity.service.impl.TokenServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerAuthenticationManagerResolver;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AppAuthenticationManagerResolverTest {
    private final AppRepository repository = mock(AppRepository.class);
    private final AppAuthenticationManagerResolver resolver = new AppAuthenticationManagerResolver(
            repository, new AppJwtDecoderFactory(new IdentityProperties()), converter());
    private final JwtIssuerAuthenticationManagerResolver springResolver =
            new JwtIssuerAuthenticationManagerResolver(resolver);

    @Test
    void resolvesEachIssuerAndUsesInjectedAuthorityMapping() {
        var identity = app("IDENTITY");
        var sample = app("HANTRAN_SAMPLE");
        register(identity);
        register(sample);

        var admin = authenticate(issue(identity, "admin orders.read"));
        var reader = authenticate(issue(sample, "orders.read"));

        assertThat(admin.isAuthenticated()).isTrue();
        assertThat(admin.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("FACTOR_BEARER", "admin", "orders.read");
        assertThat(reader.isAuthenticated()).isTrue();
        assertThat(reader.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("FACTOR_BEARER", "orders.read");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void ignoresBlankIssuersWithoutQueryingDatabase(String issuer) {
        assertThat(resolver.resolve(issuer)).isNull();
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsUnknownIssuer() {
        var token = issue(app("UNKNOWN"), "admin");
        assertThat(resolver.resolve("UNKNOWN")).isNull();
        assertRejected(token);
    }

    @Test
    void rejectsPreviouslyValidTokenAfterSoftDelete() {
        var app = app("IDENTITY");
        register(app);
        var token = issue(app, "admin");
        assertThat(authenticate(token).isAuthenticated()).isTrue();

        app.markDeleted(Instant.now());
        assertRejected(token);
        verify(repository, times(2)).findByCodeAndDeletedAtIsNull(app.getCode());
    }

    @Test
    void rejectsOldTokenAndAcceptsNewTokenAfterKeyRotation() {
        var app = app("HANTRAN_SAMPLE");
        register(app);
        var oldToken = issue(app, "orders.read");
        assertThat(authenticate(oldToken).isAuthenticated()).isTrue();

        app.setSigningKey(RandomHelper.generateSecretKey(64));
        assertRejected(oldToken);
        assertThat(authenticate(issue(app, "orders.read")).isAuthenticated()).isTrue();
        verify(repository, times(3)).findByCodeAndDeletedAtIsNull(app.getCode());
    }

    @Test
    void rejectsWrongKeyForKnownIssuer() {
        register(app("IDENTITY"));
        assertRejected(issue(app("IDENTITY"), "admin"));
    }

    @Test
    void managerRejectsOtherIssuerEvenWithSameKey() {
        var identity = app("IDENTITY");
        register(identity);
        var sample = app("HANTRAN_SAMPLE");
        sample.setSigningKey(identity.getSigningKey());
        var token = new BearerTokenAuthenticationToken(issue(sample, "admin"));
        var manager = resolver.resolve("IDENTITY");
        assertThatThrownBy(() -> manager.authenticate(token)).isInstanceOf(InvalidBearerTokenException.class);
    }

    private void register(App app) {
        when(repository.findByCodeAndDeletedAtIsNull(app.getCode()))
                .thenAnswer(invocation -> Optional.of(app).filter(a -> a.getDeletedAt() == null));
    }

    private Authentication authenticate(String token) {
        return springResolver.resolve(new MockHttpServletRequest())
                .authenticate(new BearerTokenAuthenticationToken(token));
    }

    private void assertRejected(String token) {
        assertThatThrownBy(() -> authenticate(token)).isInstanceOf(InvalidBearerTokenException.class);
    }

    private static JwtAuthenticationConverter converter() {
        var authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthorityPrefix("");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    private static App app(String code) {
        var app = new App();
        app.setCode(code);
        app.setSigningKey(RandomHelper.generateSecretKey(64));
        app.setTokenLifetimeMinutes(15);
        return app;
    }

    private static String issue(App app, String scope) {
        var account = mock(Account.class);
        when(account.getId()).thenReturn(UUID.randomUUID());
        when(account.getName()).thenReturn("An");
        return new TokenServiceImpl().generateAccessToken(account, app, null, scope);
    }
}
