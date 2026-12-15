package com.example.kyari_backend.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthFilter extends OncePerRequestFilter { // (Har request par token check karne wala guard)
    private final JwtService jwtService;

    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Claims claims = jwtService.extractClaims(header.substring(7));
                String email = claims.getSubject();
//                String role = claims.get("role", String.class);
//
//                var auth = new UsernamePasswordAuthenticationToken(
//                        email, null, List.of(new SimpleGrantedAuthority("ROLE_" + role))
//                );
//                SecurityContextHolder.getContext().setAuthentication(auth);

                String role = claims.get("role", String.class);
                if (role != null) {
                    String authority = role.startsWith("ROLE_") ? role : "ROLE_" + role;
                    var auth = new UsernamePasswordAuthenticationToken(
                            email, null, List.of(new SimpleGrantedAuthority(authority))
                    );
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }

            } catch (Exception e) {
                // Galat ya expired token hone par user unauthenticated rahega
                System.err.println("JWT Filter Error: " + e.getMessage());

            }
        }
        chain.doFilter(req, res);
    }
}