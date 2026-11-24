package com.lechon.ordering.service;

import java.util.Date;
import java.util.Map;
import javax.crypto.SecretKey;
import com.lechon.ordering.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
public class JwtServiceImpl implements JwtService {
    private final SecretKey key;
    private final long expiration;
    public JwtServiceImpl(@Value("${spring.jwt.secret}") String secret,
                          @Value("${spring.jwt.expiration}") long expiration) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        if (expiration <= 0) throw new IllegalArgumentException("JWT expiration must be positive");
        this.expiration = expiration;
    }
    private Claims parse(String token) {
        return Jwts.parser().verifyWith(key).requireIssuer("lechon-ordering").build()
                .parseSignedClaims(token).getPayload();
    }
    @Override public String extractUsername(String token) { return parse(token).getSubject(); }
    @Override public boolean isTokenValid(String token, UserDetails details) {
        Claims claims = parse(token);
        User user = (User) details;
        Number version = claims.get("version", Number.class);
        String userId = claims.get("uid", String.class);
        return user.getUsername().equals(claims.getSubject())
                && claims.getExpiration() != null && claims.getExpiration().after(new Date())
                && version != null && version.longValue() == user.getTokenVersion()
                && userId != null && userId.equals(user.getId().toString());
    }
    @Override public String generateToken(Map<String, Object> claims, UserDetails details) {
        User user = (User) details;
        return Jwts.builder().claims(claims).issuer("lechon-ordering").subject(user.getUsername())
                .claim("version", user.getTokenVersion()).claim("uid", user.getId().toString()).issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key, Jwts.SIG.HS256).compact();
    }
}
