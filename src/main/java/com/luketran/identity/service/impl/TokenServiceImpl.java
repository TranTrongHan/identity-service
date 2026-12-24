package com.luketran.identity.service.impl;

import com.luketran.identity.entity.Account;
import com.luketran.identity.entity.App;
import com.luketran.identity.entity.AppRole;
import com.luketran.identity.security.SigningKeyPolicy;
import com.luketran.identity.service.TokenService;
import io.jsonwebtoken.Jwts;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT Token generation using JJWT library.
 *
 * Each App has its own signing key -> token from App A cannot be used in App B (security isolation).
 */
@Service
public class TokenServiceImpl implements TokenService {

    @Override
    public String generateAccessToken(Account account, App app, AppRole role, String effectiveScope) {

        SecretKey key = SigningKeyPolicy.requireSigningKey(app.getSigningKey());

        Instant now = Instant.now();
        Instant expiry = now.plus(app.getTokenLifetimeMinutes(), ChronoUnit.MINUTES);

        Map<String, Object> claims = new HashMap<>();
        claims.put("id", account.getId().toString());
        claims.put("tokenVersion", account.getTokenVersion());
        claims.put("name", account.getName());

        if (account.getAvatarUrl() != null && !account.getAvatarUrl().isBlank()) {
            claims.put("avatarUrl", account.getAvatarUrl());
        }

        if (role != null) {
            claims.put("roleCode", role.getCode());
            claims.put("roleName", role.getName());
        }

        claims.put("scope", effectiveScope);

        return Jwts.builder()
                .issuer(app.getCode())           // issuer = app code (dùng để resolve signing key khi validate)
                .issuedAt(Date.from(now))         // iat
                .expiration(Date.from(expiry))    // exp
                .claims(claims)                   // custom claims
                .signWith(key, Jwts.SIG.HS512)
                .compact();                       // serialize → "eyJhbG..."
    }
}
