package com.luketran.identity.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Cấu hình Identity tương tự IdentityAppsetting bên .NET.
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "identity")
public class IdentityProperties {
    private final Security security = new Security();

    @Getter
    public static class Security {
        private final Jwt jwt = new Jwt();
    }

    @Getter
    @Setter
    public static class Jwt {
        private Duration clockSkew = Duration.ofSeconds(60);
    }
}
