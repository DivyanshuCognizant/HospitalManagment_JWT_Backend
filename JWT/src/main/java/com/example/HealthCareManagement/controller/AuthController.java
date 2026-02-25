package com.example.HealthCareManagement.controller;

import com.example.HealthCareManagement.dto.AuthResponse;
import com.example.HealthCareManagement.dto.LoginRequest; // Necessary DTO import
import com.example.HealthCareManagement.entity.User;
import com.example.HealthCareManagement.repository.UserRepository;
import com.example.HealthCareManagement.service.AuthService;
import com.example.HealthCareManagement.utility.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;
    private final UserRepository userRepo;

    public AuthController(AuthService authService, JwtUtil jwtUtil, UserRepository userRepo) {
        this.authService = authService;
        this.jwtUtil = jwtUtil;
        this.userRepo = userRepo;
    }

    // 1. Register Module
    @PostMapping("/register")
    public ResponseEntity<User> register(@RequestBody User user) {
        return ResponseEntity.ok(authService.register(user));
    }

    // 2. Login Module (JWT & Role-Based Access Control)
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginData) {
        // Now using the getters from the separate DTO class
        User user = authService.login(loginData.getEmail(), loginData.getPassword());

        String roleName = String.valueOf(user.getRole());
        String token = jwtUtil.generateToken(user.getEmail(), roleName);

        // 3. Return the FULL object
        return ResponseEntity.ok(new AuthResponse(token, roleName));
    }

    // 3. Profile Management
    @PutMapping("/update-profile")
    public ResponseEntity<?> updateDoctorProfile(Principal principal, @RequestBody User updatedData) {
        // principal.getName() gives us the email from the JWT
        User profile = authService.updateDoctorByEmail(principal.getName(), updatedData);
        return ResponseEntity.ok(profile);
    }

    @PutMapping("/update-patient")
    public ResponseEntity<?> updatePatientProfile(Principal principal, @RequestBody User updatedData) {
        if (principal == null) {
            return ResponseEntity.status(401).body("User not authenticated");
        }
        return ResponseEntity.ok(authService.updatePatientByEmail(principal.getName(), updatedData));
    }

    // 4. Password Security Module
    @PutMapping("/{id}/change-password")
    public ResponseEntity<String> changePassword(
            @PathVariable Long id,
            @RequestBody Map<String, String> passwordData) {
        authService.changePassword(id, passwordData.get("oldPassword"), passwordData.get("newPassword"));
        return ResponseEntity.ok("Password updated successfully.");
    }

    // 5. Public Directory
    @GetMapping("/doctors")
    public ResponseEntity<List<User>> getAllDoctors() {
        // Returns the full User objects so the Patient can identify the doctor
        return ResponseEntity.ok(userRepo.findByRole("DOCTOR"));
    }

//added for frontend
    @GetMapping("/me")
    public ResponseEntity<User> getCurrentUser(java.security.Principal principal) {
        // principal.getName() returns the email stored in the JWT token
        User user = authService.getUserByEmail(principal.getName());
        return ResponseEntity.ok(user);
    }
}