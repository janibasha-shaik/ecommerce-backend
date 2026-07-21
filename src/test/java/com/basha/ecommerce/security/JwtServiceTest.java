package com.basha.ecommerce.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.Key;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET =
            "my-secret-key-that-is-long-enough-for-hmac-sha256-algorithm";

    private static final long ACCESS_EXPIRATION = 3_600_000;      // 1 hour
    private static final long REFRESH_EXPIRATION = 86_400_000;    // 24 hours

    private JwtService jwtService;

    private String email;
    private String accessToken;
    private String refreshToken;

    @BeforeEach
    void setUp() {

        jwtService = new JwtService(
                SECRET,
                ACCESS_EXPIRATION,
                REFRESH_EXPIRATION
        );

        email = "test@example.com";
        accessToken = jwtService.generateAccessToken(email);
        refreshToken = jwtService.generateRefreshToken(email);
    }

    @Test
    void generateAccessToken_ShouldGenerateValidJwt() {

        String token = jwtService.generateAccessToken(email);

        assertNotNull(token);
        assertEquals(3, token.split("\\.").length);
    }

    @Test
    void generateRefreshToken_ShouldGenerateValidJwt() {

        String token = jwtService.generateRefreshToken(email);

        assertNotNull(token);
        assertEquals(3, token.split("\\.").length);
    }

    @Test
    void generateAccessToken_ShouldGenerateDifferentTokensForDifferentUsers() {

        String token1 = jwtService.generateAccessToken("user1@example.com");
        String token2 = jwtService.generateAccessToken("user2@example.com");

        assertNotEquals(token1, token2);
    }

    @Test
    void generateRefreshToken_ShouldGenerateDifferentTokensForDifferentUsers() {

        String token1 = jwtService.generateRefreshToken("user1@example.com");
        String token2 = jwtService.generateRefreshToken("user2@example.com");

        assertNotEquals(token1, token2);
    }

    @Test
    void accessAndRefreshTokens_ShouldBeDifferent() {

        assertNotEquals(accessToken, refreshToken);
    }

    @Test
    void refreshToken_ShouldExpireAfterAccessToken() {

        Date accessExpiry = jwtService.extractExpiration(accessToken);
        Date refreshExpiry = jwtService.extractExpiration(refreshToken);

        assertTrue(refreshExpiry.after(accessExpiry));
    }

    @Test
    void extractUsername_ShouldReturnEmail_FromAccessToken() {

        assertEquals(email, jwtService.extractUsername(accessToken));
    }

    @Test
    void extractUsername_ShouldReturnEmail_FromRefreshToken() {

        assertEquals(email, jwtService.extractUsername(refreshToken));
    }

    @Test
    void extractExpiration_ShouldReturnFutureDate() {

        Date expiration = jwtService.extractExpiration(accessToken);

        assertNotNull(expiration);
        assertTrue(expiration.after(new Date()));
    }

    @Test
    void isTokenExpired_ShouldReturnFalse_ForValidAccessToken() {

        assertFalse(jwtService.isTokenExpired(accessToken));
    }

    @Test
    void isTokenExpired_ShouldReturnFalse_ForValidRefreshToken() {

        assertFalse(jwtService.isTokenExpired(refreshToken));
    }

    @Test
    void isTokenValid_ShouldReturnTrue_ForValidAccessToken() {

        assertTrue(jwtService.isTokenValid(accessToken, email));
    }

    @Test
    void isTokenValid_ShouldReturnTrue_ForValidRefreshToken() {

        assertTrue(jwtService.isTokenValid(refreshToken, email));
    }

    @Test
    void isTokenValid_ShouldReturnFalse_ForWrongEmail() {

        assertFalse(jwtService.isTokenValid(accessToken, "wrong@example.com"));
    }

    @Test
    void isTokenValid_ShouldReturnFalse_ForExpiredToken() {

        Key key = Keys.hmacShaKeyFor(SECRET.getBytes());

        String expiredToken = Jwts.builder()
                .subject(email)
                .issuedAt(new Date(System.currentTimeMillis() - 10_000))
                .expiration(new Date(System.currentTimeMillis() - 5_000))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();

        assertFalse(jwtService.isTokenValid(expiredToken, email));
    }

    @Test
    void extractUsername_ShouldThrowException_ForInvalidToken() {

        assertThrows(Exception.class,
                () -> jwtService.extractUsername("invalid-token"));
    }

    @Test
    void isTokenValid_ShouldReturnFalse_ForInvalidToken() {

        assertFalse(jwtService.isTokenValid("invalid-token", email));
    }

    @Test
    void isTokenValid_ShouldReturnFalse_ForTamperedToken() {
        String[] parts = accessToken.split("\\.");

        String payload = parts[1];
        payload = payload.substring(0, 5) + "x" + payload.substring(6);

        String tamperedToken = parts[0] + "." + payload + "." + parts[2];
        assertFalse(jwtService.isTokenValid(tamperedToken, email));
    }

    @Test
    void extractUsername_ShouldThrowException_ForNullToken() {

        assertThrows(Exception.class,
                () -> jwtService.extractUsername(null));
    }

    @Test
    void extractUsername_ShouldThrowException_ForEmptyToken() {

        assertThrows(Exception.class,
                () -> jwtService.extractUsername(""));
    }

    @Test
    void isTokenValid_ShouldReturnFalse_ForNullToken() {

        assertFalse(jwtService.isTokenValid(null, email));
    }

    @Test
    void isTokenValid_ShouldReturnFalse_ForEmptyToken() {

        assertFalse(jwtService.isTokenValid("", email));
    }
}