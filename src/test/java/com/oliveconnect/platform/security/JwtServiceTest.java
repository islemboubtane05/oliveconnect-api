package com.oliveconnect.platform.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    @Test
    void generateAndValidate_secretWithDashes_succeeds() {
        JwtService jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "SECRET_KEY", "change-me-to-a-random-string-of-at-least-32-characters");
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 86400000L);

        UserDetails user = new User("ahmed@olive.tn", "hash", Collections.singleton(() -> "ROLE_AGRICULTEUR"));
        String token = jwtService.generateToken(user);

        assertEquals("ahmed@olive.tn", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, user));
    }
}
