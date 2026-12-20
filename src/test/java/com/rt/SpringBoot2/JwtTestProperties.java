package com.rt.SpringBoot2;

import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.test.context.DynamicPropertyRegistry;

final class JwtTestProperties {

    static final String SIGNING_KEY = Encoders.BASE64.encode(
            Keys.secretKeyFor(SignatureAlgorithm.HS256).getEncoded());

    private JwtTestProperties() {
    }

    static void register(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> SIGNING_KEY);
    }
}
