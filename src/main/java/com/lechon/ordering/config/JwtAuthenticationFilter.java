package com.lechon.ordering.config;

import java.io.IOException;
import com.lechon.ordering.service.JwtService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UserDetailsService users;
    private final SecurityErrorWriter errors;
    public JwtAuthenticationFilter(JwtService jwtService, UserDetailsService users, SecurityErrorWriter errors) {
        this.jwtService = jwtService; this.users = users; this.errors = errors;
    }
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.equals("/api/auth/login") || path.equals("/api/auth/register")
                || path.equals("/docs") || path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs");
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null) { chain.doFilter(request, response); return; }
        if (!header.regionMatches(true, 0, "Bearer ", 0, 7) || header.substring(7).isBlank()) {
            errors.write(response, 401, "Use Authorization: Bearer <token>"); return;
        }
        try {
            String token = header.substring(7).trim();
            String email = jwtService.extractUsername(token);
            var user = users.loadUserByUsername(email); // Read current roles from DB on every request.
            if (!jwtService.isTokenValid(token, user)) throw new IllegalArgumentException("Invalid token");
            var authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException ex) {
            SecurityContextHolder.clearContext();
            errors.write(response, 401, "Token is invalid or expired. Log in again."); return;
        }
        chain.doFilter(request, response);
    }
}
