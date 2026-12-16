package com.homso.security;

import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.homso.entity.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtUtil {

    private final SecretKey secretKey;

    private static final long EXPIRATION_TIME =
            24 * 60 * 60 * 1000L;

    public JwtUtil(
            @Value("${jwt.secret}") String secret) {

        this.secretKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secret));
    }

    // ==========================================
    // GENERATE TOKEN
    // ==========================================

    public String generateToken(User user) {

        if (user == null ||
                !Boolean.TRUE.equals(user.getActive())) {

            throw new IllegalArgumentException(
                    "Cannot generate token for inactive user");
        }

        Date now = new Date();

        return Jwts.builder()
                .subject(user.getEmail())
                .claim("role", user.getRole().name())
                .issuedAt(now)
                .expiration(
                        new Date(now.getTime() + EXPIRATION_TIME))
                .signWith(secretKey)
                .compact();
    }

    // ==========================================
    // EXTRACT EMAIL
    // ==========================================

    public String extractEmail(String token) {

        return getClaims(token).getSubject();
    }

    // ==========================================
    // VALIDATE TOKEN
    // ==========================================

    public boolean isTokenValid(String token) {

        try {

            Claims claims = getClaims(token);

            String email = claims.getSubject();

            String role = claims.get(
                    "role",
                    String.class);

            Date expiration = claims.getExpiration();

            return email != null
                    && !email.isBlank()
                    && role != null
                    && !role.isBlank()
                    && expiration != null
                    && expiration.after(new Date());

        } catch (Exception ex) {

            return false;
        }
    }

    // ==========================================
    // EXTRACT ROLE
    // ==========================================

    public String extractRole(String token) {

        return getClaims(token).get(
                "role",
                String.class);
    }

    // ==========================================
    // GET CLAIMS
    // ==========================================

    private Claims getClaims(String token) {

        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}