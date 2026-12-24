package com.luketran.identity.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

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

    /**
     * Danh sách User ID được phép bypass kiểm tra thời hạn token (ValidateLifetime = false).
     */
    private List<String> bypassUserIds = new ArrayList<>();
}
