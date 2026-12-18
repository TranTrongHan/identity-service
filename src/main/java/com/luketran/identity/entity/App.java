package com.luketran.identity.entity;

import com.luketran.identity.entity.jpa.BaseJpaEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "app")
public class App extends BaseJpaEntity {

    @Column(name = "code", nullable = false, unique = true, length = 100)
    private String code;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "signing_key", nullable = false, length = 128)
    private String signingKey;

    @Column(name = "token_lifetime_minutes", nullable = false)
    private int tokenLifetimeMinutes;

    @Column(name = "session_lifetime_minutes", nullable = false)
    private int sessionLifetimeMinutes;

    @Column(name = "google_client_id", length = 200)
    private String googleClientId;

    @Column(name = "google_client_secret", length = 200)
    private String googleClientSecret;

    @Column(name = "google_allowed_domain", length = 200)
    private String googleAllowedDomain;

    @Column(name = "reset_password_url_template", length = 500)
    private String resetPasswordUrlTemplate;
}
