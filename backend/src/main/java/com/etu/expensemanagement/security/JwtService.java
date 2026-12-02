package com.etu.expensemanagement.security;

import com.etu.expensemanagement.exception.UnauthorizedException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Date;

/**
 * Creates and checks the signed login token. The token carries only the employee id and an expiry;
 * everything else (role, department) is read from the database on each request, so a role change
 * takes effect immediately.
 */
@Component
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey key;
    private final long ttlSeconds;

    public JwtService(@Value("${app.auth.jwt-secret:}") String secret,
                      @Value("${app.auth.token-ttl-minutes:480}") long ttlMinutes) {
        byte[] bytes;
        if (secret == null || secret.isBlank()) {
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            log.warn("JWT_SECRET is not set: using a random key. Every token becomes invalid when the server restarts.");
        } else {
            bytes = secret.getBytes(StandardCharsets.UTF_8);
            if (bytes.length < MIN_SECRET_BYTES) {
                throw new IllegalStateException("app.auth.jwt-secret (JWT_SECRET) must be at least 32 characters");
            }
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.ttlSeconds = ttlMinutes * 60;
    }

    public String issue(int employeeId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(employeeId))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public long getTtlSeconds() {
        return ttlSeconds;
    }

    /** Returns the employee id inside a valid, unexpired token; anything else is a 401. */
    public long parseEmployeeId(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            long id = Long.parseLong(claims.getSubject());
            if (id <= 0) {
                throw new NumberFormatException("non-positive id");
            }
            return id;
        } catch (JwtException | IllegalArgumentException e) { // NumberFormatException is an IllegalArgumentException
            throw new UnauthorizedException("Invalid or expired token");
        }
    }
}