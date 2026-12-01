package com.yaswanth.creditscore.credit.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;

import jakarta.servlet.FilterChain;

class JwtAuthenticationFilterTest {
    private static final String JWT_SECRET = "local-dev-jwt-secret-key-change-in-prod-2026";

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void acceptsTokenIssuedWithUsermsClaims() throws Exception {
        String token = JWT.create()
                .withSubject("test-user")
                .withClaim("userId", 42L)
                .withClaim("role", "USER")
                .withIssuedAt(Instant.now())
                .withExpiresAt(Instant.now().plusSeconds(60))
                .sign(Algorithm.HMAC256(JWT_SECRET));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        boolean[] chainReached = { false };
        FilterChain chain = (req, res) -> chainReached[0] = true;

        new JwtAuthenticationFilter(JWT_SECRET).doFilter(request, response, chain);

        assertTrue(chainReached[0]);
        assertEquals(42, SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        assertEquals(200, response.getStatus());
    }
}
