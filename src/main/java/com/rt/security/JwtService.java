package com.rt.security;

import java.security.Key;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import javax.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private static final String ISSUER = "SpringBoot2";

    private final String base64Secret;
    private final long expirationMs;
    private Key signingKey;

    public JwtService(
            @Value("${app.jwt.secret}") String base64Secret,
            @Value("${app.jwt.expiration-ms:3600000}") long expirationMs) {
        this.base64Secret = base64Secret;
        this.expirationMs = expirationMs;
    }

    @PostConstruct
    void initialize() {
        if (expirationMs <= 0) {
            throw new IllegalStateException("JWT expiration must be greater than zero");
        }
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
    }

    public String generateToken(Authentication authentication) {
        Date issuedAt = new Date();
        Date expiresAt = new Date(issuedAt.getTime() + expirationMs);
        List<String> authorities = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .collect(Collectors.toList());

        return Jwts.builder()
                .setIssuer(ISSUER)
                .setSubject(authentication.getName())
                .claim("authorities", authorities)
                .setIssuedAt(issuedAt)
                .setExpiration(expiresAt)
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims validateToken(String token) {
        Claims claims = parseClaims(token);
        Date expiration = claims.getExpiration();
        if (expiration == null) {
            throw new IllegalArgumentException("JWT expiration is required");
        }
        if (!expiration.after(new Date())) {
            throw new IllegalArgumentException("JWT has expired");
        }
        if (claims.getSubject() == null || claims.getSubject().trim().isEmpty()) {
            throw new IllegalArgumentException("JWT subject is required");
        }
        return claims;
    }

    public List<String> extractAuthorities(Claims claims) {
        List<?> claim = claims.get("authorities", List.class);
        List<String> authorities = new ArrayList<>();
        if (claim != null) {
            for (Object authority : claim) {
                if (authority instanceof String) {
                    authorities.add((String) authority);
                }
            }
        }
        return authorities;
    }

    public long getExpirationSeconds() {
        return expirationMs / 1000;
    }

    private Claims parseClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .requireIssuer(ISSUER)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}
