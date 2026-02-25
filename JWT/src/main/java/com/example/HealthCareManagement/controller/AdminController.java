package com.example.HealthCareManagement.controller;

import com.example.HealthCareManagement.entity.User;
import com.example.HealthCareManagement.repository.*;
import com.example.HealthCareManagement.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepo;
    private final AuthService authService;
    private final AppointmentRepository appointmentRepo;
    private final AvailabilityRepository availabilityRepo;
    private final MedicalHistoryRepository medicalHistoryRepo;
    private final NotificationRepository notificationRepo;

    public AdminController(UserRepository userRepo, AuthService authService,
                           AppointmentRepository appointmentRepo,
                           AvailabilityRepository availabilityRepo,
                           MedicalHistoryRepository medicalHistoryRepo,
                           NotificationRepository notificationRepo) {
        this.userRepo = userRepo;
        this.authService = authService;
        this.appointmentRepo = appointmentRepo;
        this.availabilityRepo = availabilityRepo;
        this.medicalHistoryRepo = medicalHistoryRepo;
        this.notificationRepo = notificationRepo;
    }

    /**
     * 1. View all doctors waiting for verification.
     * Doctors with @apollo.com start with enabled = false.
     */
    @GetMapping("/pending-doctors")
    public ResponseEntity<List<User>> getPendingDoctors() {
        List<User> pending = userRepo.findByRole("DOCTOR").stream()
                .filter(u -> !u.isEnabled())
                .collect(Collectors.toList());
        return ResponseEntity.ok(pending);
    }

    /**
     * 2. Approve a specific doctor.
     * This flips the 'enabled' switch to true.
     */
    @PutMapping("/approve/{id}")
    public ResponseEntity<String> approve(@PathVariable Long id) {
        authService.approveUser(id);
        return ResponseEntity.ok("User with ID " + id + " has been approved successfully.");
    }

    /**
     * 3. Oversight: View all registered users (Patients & Doctors).
     */
    @GetMapping("/all-users")
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userRepo.findAll());
    }

    @DeleteMapping("/delete-user/{userId}")
    @Transactional
    public ResponseEntity<String> deleteUser(@PathVariable Long userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Delete notifications first
        notificationRepo.deleteByRecipientId(userId);

        // Delete related records
        if ("DOCTOR".equals(user.getRole())) {
            availabilityRepo.deleteByDoctorId(userId);
            appointmentRepo.deleteByDoctorId(userId);
            medicalHistoryRepo.deleteByDoctorId(userId);
        } else {
            appointmentRepo.deleteByPatientId(userId);
            medicalHistoryRepo.deleteByPatientId(userId);
        }

        userRepo.delete(user);
        return ResponseEntity.ok("User deleted successfully");
    }
    
    /**
     * Deactivate user - revoke access
     */
    @PutMapping("/deactivate/{userId}")
    public ResponseEntity<String> deactivateUser(@PathVariable Long userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        user.setEnabled(false);
        userRepo.save(user);
        
        return ResponseEntity.ok("User access revoked successfully");
    }
    
    /**
     * Reactivate user - restore access
     */
    @PutMapping("/reactivate/{userId}")
    public ResponseEntity<String> reactivateUser(@PathVariable Long userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        user.setEnabled(true);
        userRepo.save(user);
        
        return ResponseEntity.ok("User access restored successfully");
    }
}