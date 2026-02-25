package com.example.HealthCareManagement.config;

import com.example.HealthCareManagement.utility.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Component
public class JwtFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    public JwtFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        // 1. Get the Authorization Header
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);

            try {
                // 2. Extract Data from Token
                String email = jwtUtil.extractEmail(token);
                String role = jwtUtil.extractRole(token);

                // 3. Authenticate if not already authenticated in this request context
                if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {

                    // IMPORTANT: Spring Security requires the "ROLE_" prefix for hasRole() checks
                    // If your DB role is "DOCTOR", this creates "ROLE_DOCTOR"
                    SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + role.toUpperCase());

                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            email, null, Collections.singletonList(authority));

                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    // 4. Set the Security Context
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            } catch (Exception e) {
                // Log the error and continue without setting authentication
                // This will result in a 403 or 401 based on SecurityConfig
                logger.error("JWT Authentication failed: " + e.getMessage());
            }
        }

        // 5. Continue the filter chain
        filterChain.doFilter(request, response);
    }
}