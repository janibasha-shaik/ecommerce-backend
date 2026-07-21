package com.basha.ecommerce.security;


import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.Date;

@Service
public class JwtService {

    private final String JWT_SECRET;
    private final long ACCESS_EXPIRATION_TIME;
    private final long REFRESH_EXPIRATION_TIME;

    public JwtService(@Value("${jwt.secret}") String jwtSecret,
                      @Value("${jwt.access-expiration}") long expirationTime,
                      @Value("${jwt.refresh-expiration}") long refreshExpiration) {
        this.JWT_SECRET = jwtSecret;
        this.ACCESS_EXPIRATION_TIME = expirationTime;
        this.REFRESH_EXPIRATION_TIME = refreshExpiration;
    }

    private Claims extractAllClaims(String token){
        return Jwts.parser()
                .setSigningKey(getSignInKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
    public String generateAccessToken(String email){
        return buildToken(email, ACCESS_EXPIRATION_TIME);
    }
    public String generateRefreshToken(String email){
        return buildToken(email, REFRESH_EXPIRATION_TIME);
    }
    private String buildToken(String email,long expiration){

        Date now = new Date();

        Date expiry = new Date(now.getTime()+expiration);

        return Jwts.builder()
                .subject(email)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSignInKey(),SignatureAlgorithm.HS256)
                .compact();
    }
    private Key getSignInKey(){

        return Keys.hmacShaKeyFor(JWT_SECRET.getBytes());
    }
    public String extractUsername(String token){
        return extractAllClaims(token)
                .getSubject();
    }
    public Date extractExpiration(String token){
        return extractAllClaims(token)
                .getExpiration();
    }

    public boolean isTokenExpired(String token){

        return extractExpiration(token).before(new Date());
    }
    public boolean isTokenValid(String token, String email) {
        try {
            return extractUsername(token).equals(email)
                    && !isTokenExpired(token);
        } catch (Exception e) {
            return false;
        }
    }

}
