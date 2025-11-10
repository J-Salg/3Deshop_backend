package com.example.eshop.service;

import java.lang.reflect.Field;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.User;

import com.example.eshop.security.JwtService;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;

@ExtendWith(MockitoExtension.class)
@DisplayName("Jwt Service Unit Tests")
class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() throws Exception {
        jwtService = new JwtService();

        String rawKey = "01234567890123456789012345678901"; 
        String b64 = Base64.getEncoder().encodeToString(rawKey.getBytes());

        Field secretField = JwtService.class.getDeclaredField("secretKey");
        secretField.setAccessible(true);
        secretField.set(jwtService, b64);

        Field expField = JwtService.class.getDeclaredField("jwtExpiration");
        expField.setAccessible(true);
        expField.setLong(jwtService, 3600_000L);

        Field refreshField = JwtService.class.getDeclaredField("refreshExpiration");
        refreshField.setAccessible(true);
        refreshField.setLong(jwtService, 86_400_000L);
    }

    @Test
    void generateAndValidateTokenSuccess() {
        var userDetails = User.withUsername("john").password("pwd").roles("USER").build();

        String token = jwtService.generateToken(userDetails);
        assertNotNull(token);

        boolean valid;
        try {
            valid = jwtService.isTokenValid(token, userDetails);
        } catch (JwtException | IllegalArgumentException ex) {
            valid = false;
        }

        assertTrue(valid);
        assertEquals("john", jwtService.extractUsername(token));
    }

    @Test
    void validateTokenTamperedTokenHandledGracefully() {
        var userDetails = User.withUsername("john").password("pwd").roles("USER").build();

        String token = jwtService.generateToken(userDetails);
        String tampered = token + "tamper";

        try {
            boolean ok = jwtService.isTokenValid(tampered, userDetails);
            assertFalse(ok, "Tampered token should be invalid");
        } catch (JwtException | IllegalArgumentException ex) {
            assertTrue(ex instanceof JwtException || ex instanceof IllegalArgumentException);
        }
    }

    @Test
    void expiredTokenIsNotValid() throws Exception {
        Field expField = JwtService.class.getDeclaredField("jwtExpiration");
        expField.setAccessible(true);
        expField.setLong(jwtService, 20L); 

        var userDetails = User.withUsername("john").password("pwd").roles("USER").build();
        String token = jwtService.generateToken(userDetails);

        Thread.sleep(50);

        assertThrows(ExpiredJwtException.class, () -> jwtService.extractUsername(token));

        boolean valid;
        try {
            valid = jwtService.isTokenValid(token, userDetails);
        } catch (JwtException | IllegalArgumentException ex) {
            valid = false;
        }
        assertFalse(valid);
    }
}