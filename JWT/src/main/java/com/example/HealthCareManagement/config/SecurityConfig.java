package com.example.HealthCareManagement.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtFilter jwtFilter;

    public SecurityConfig(JwtFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception -> exception
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"error\": \"Access Denied: You do not have the required role.\"}");
                        })
                )
                .authorizeHttpRequests(auth -> auth
                        // 1. PUBLIC: Strictly open these up for login/register/directory
                        .requestMatchers("/auth/login", "/auth/register", "/auth/doctors").permitAll()
                        .requestMatchers("/api/search/**").permitAll()


                        // 2. ADMIN: Restricted to ROLE_ADMIN
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        // 3. DOCTOR: Restricted to ROLE_DOCTOR
                        .requestMatchers("/auth/update-doctor").hasRole("DOCTOR")
                        .requestMatchers("/api/availability/bulk-add").hasRole("DOCTOR")
                        .requestMatchers("/api/appointments/my-appointments/doctor").hasRole("DOCTOR")
                        .requestMatchers("/api/appointments/complete/**").hasRole("DOCTOR")

                        // 4. PATIENT: Restricted to ROLE_PATIENT
                        .requestMatchers("/auth/update-patient").hasRole("PATIENT")
                        .requestMatchers("/api/appointments/my-appointments/patient").hasRole("PATIENT")
                        .requestMatchers("/api/appointments/book/**").hasRole("PATIENT")

                        // 5. ANY AUTHENTICATED USER
                        .requestMatchers("/api/availability/view/**").authenticated()
                        .requestMatchers("/auth/change-password/**").authenticated()

                        // Catch-all
                        .anyRequest().authenticated()
                )
                // Add the filter
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // Allow React frontend
        configuration.setAllowedOrigins(Arrays.asList("http://localhost:3000"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "Cache-Control"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
// Allow everyone to search doctors