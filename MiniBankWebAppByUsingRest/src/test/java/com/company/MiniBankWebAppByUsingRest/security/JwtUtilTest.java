package com.company.MiniBankWebAppByUsingRest.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private static final String TEST_SECRET = "Test_Secret_Key_For_MiniBank_Unit_Tests_At_Least_32_Bytes_Long";

    @Test
    void generateAndValidateToken_ShouldSucceed_WhenUsernameMatches() {
        JwtUtil jwtUtil = new JwtUtil(TEST_SECRET, 60_000L);

        String token = jwtUtil.generateToken("john_doe");

        assertNotNull(token);
        assertEquals("john_doe", jwtUtil.extractUsername(token));
        assertTrue(jwtUtil.validateToken(token, "john_doe"));
    }

    @Test
    void validateToken_ShouldReturnFalse_WhenUsernameDoesNotMatch() {
        JwtUtil jwtUtil = new JwtUtil(TEST_SECRET, 60_000L);
        String token = jwtUtil.generateToken("john_doe");

        assertFalse(jwtUtil.validateToken(token, "other_user"));
    }

    @Test
    void validateToken_ShouldReturnFalse_WhenTokenIsExpired() {
        JwtUtil jwtUtil = new JwtUtil(TEST_SECRET, -1_000L);
        String expiredToken = jwtUtil.generateToken("john_doe");

        assertFalse(jwtUtil.validateToken(expiredToken, "john_doe"));
    }

    @Test
    void validateToken_ShouldReturnFalse_WhenTokenIsMalformed() {
        JwtUtil jwtUtil = new JwtUtil(TEST_SECRET, 60_000L);

        assertFalse(jwtUtil.validateToken("not.a.valid.jwt", "john_doe"));
        assertFalse(jwtUtil.validateToken(null, "john_doe"));
    }

    @Test
    void constructor_ShouldThrowException_WhenSecretIsBlank() {
        assertThrows(IllegalStateException.class, () -> new JwtUtil("   ", 60_000L));
        assertThrows(IllegalStateException.class, () -> new JwtUtil(null, 60_000L));
    }
}
