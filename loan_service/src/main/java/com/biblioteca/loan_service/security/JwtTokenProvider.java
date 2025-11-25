package com.biblioteca.loan_service.security;

import java.security.Key;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtTokenProvider {

    @Value("${jwt.secret}")
    private String jwtSecret; 

    private Key getSigningKey() {
        // Usamos getBytes() para coincidir con User-Service y Book-Service.
        return Keys.hmacShaKeyFor(jwtSecret.getBytes());
    }

    public String getUsernameFromJWT(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
        return claims.getSubject();
    }

    public String getRolesFromJWT(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
                
        Object roles = claims.get("roles");
        if (roles == null) return "";
        if (roles instanceof String) return (String) roles;
        if (roles instanceof java.util.Collection) {
            @SuppressWarnings("unchecked")
            java.util.Collection<Object> c = (java.util.Collection<Object>) roles;
            return c.stream().map(Object::toString).collect(Collectors.joining(","));
        }
        return roles.toString();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder().setSigningKey(getSigningKey()).build().parseClaimsJws(token);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}