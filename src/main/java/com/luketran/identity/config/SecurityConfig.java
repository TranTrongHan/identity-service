package com.luketran.identity.config;

import com.luketran.identity.repository.AppRepository;
import com.luketran.identity.security.AppAuthenticationManagerResolver;
import com.luketran.identity.security.AppJwtDecoderFactory;
import org.hantran.boot.security.configurer.HantranSecurityConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtIssuerAuthenticationManagerResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain publicChain(HttpSecurity http) throws Exception {
        // Login and refresh authenticate their own credentials, even with a stale Bearer header.
        return http.securityMatcher(publicEndpoints())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    private RequestMatcher publicEndpoints() {
        var path = PathPatternRequestMatcher.withDefaults();
        return new OrRequestMatcher(
                path.matcher(POST, "/Identity/Login/Password"),
                path.matcher(POST, "/Identity/Login/Google/WithAccess"),
                path.matcher(POST, "/Identity/Auth/Google"),
                path.matcher(POST, "/Identity/RefreshToken"),
                path.matcher(POST, "/Setup/Initialize"),
                path.matcher(GET, "/swagger-ui.html"),
                path.matcher(GET, "/swagger-ui/**"),
                path.matcher(GET, "/v3/api-docs/**"),
                path.matcher(GET, "/actuator/health"));
    }

    @Bean
    JwtDecoder identityDecoder(AppRepository repository, AppJwtDecoderFactory factory) {
        // IDENTITY is created after startup. Resolve its current key on every admin request.
        return token -> {
            var app = repository.findByCodeAndDeletedAtIsNull("IDENTITY")
                    .orElseThrow(() -> new BadJwtException("Invalid issuer"));
            return factory.create(app).decode(token);
        };
    }

    @Bean
    @Order(2)
    SecurityFilterChain adminChain(HttpSecurity http, JwtDecoder identityDecoder,
                                   JwtAuthenticationConverter converter, AuthenticationEntryPoint entryPoint,
                                   AccessDeniedHandler deniedHandler) throws Exception {
        var hantran = HantranSecurityConfigurer.jwt(identityDecoder, converter, entryPoint, deniedHandler);
        return http.securityMatcher("/Admin/**", "/AppPermission/All", "/AppRole/All")
                .csrf(AbstractHttpConfigurer::disable)
                .with(hantran, Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth.anyRequest().hasAuthority("admin"))
                .build();
    }

    @Bean
    @Order(3)
    SecurityFilterChain forceLogoutChain(HttpSecurity http, AppAuthenticationManagerResolver appResolver,
                                         AuthenticationEntryPoint entryPoint,
                                         AccessDeniedHandler deniedHandler) throws Exception {
        var resolver = new JwtIssuerAuthenticationManagerResolver(appResolver);
        var hantran = HantranSecurityConfigurer.withResolver(resolver, entryPoint, deniedHandler);
        return http.csrf(AbstractHttpConfigurer::disable)
                .with(hantran, Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(GET, "/Identity/ForceLogout").authenticated()
                        .anyRequest().denyAll())
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
