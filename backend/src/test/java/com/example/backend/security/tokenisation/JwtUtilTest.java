package com.example.backend.security.tokenisation;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private final JwtUtil jwtUtil = new JwtUtil();

    @Test
    void generateTokenAndExtractUsername() {
        UserDetails user = User.withUsername("alice")
                .password("secret")
                .roles("ADMIN")
                .build();

        String token = jwtUtil.generateToken(user);

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertEquals("alice", jwtUtil.extractUsername(token));
    }
}
