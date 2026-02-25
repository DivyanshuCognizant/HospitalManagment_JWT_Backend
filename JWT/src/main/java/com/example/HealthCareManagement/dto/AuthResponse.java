package com.example.HealthCareManagement.dto;

public class AuthResponse {
    private String token;
    private String role;

    public AuthResponse(String token, String role) {
        this.token = token;
        this.role = role;
    }

    // Getters are required for Jackson to convert this to JSON
    public String getToken() { return token; }
    public String getRole() { return role; }
}