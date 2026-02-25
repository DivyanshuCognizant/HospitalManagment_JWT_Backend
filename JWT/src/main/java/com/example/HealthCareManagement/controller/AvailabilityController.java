package com.example.HealthCareManagement.controller;

import com.example.HealthCareManagement.dto.AvailabilityDTO;
import com.example.HealthCareManagement.entity.Availability;
import com.example.HealthCareManagement.service.AvailabilityService;
import org.springframework.http.ResponseEntity;
import com.example.HealthCareManagement.entity.User;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/availability")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }
    @GetMapping("/doctors")
    public ResponseEntity<List<User>> getDoctors() {
        // We use availabilityService instead of userRepo directly
        return ResponseEntity.ok(availabilityService.getAllDoctors());
    }

    // UI Standard: No ID in URL. We extract identity from the JWT Principal.
    @PostMapping("/bulk-add")
    public ResponseEntity<List<Availability>> addBulkSlots(
            Principal principal,
            @RequestBody List<AvailabilityDTO> dtos) {
        // principal.getName() returns the email stored in the JWT Subject
        return ResponseEntity.ok(availabilityService.addBulkAvailabilityByEmail(principal.getName(), dtos));
    }

    // For the UI to show the logged-in doctor their own slots
    @GetMapping("/my-slots")
    public ResponseEntity<List<Availability>> getMySlots(Principal principal) {
        return ResponseEntity.ok(availabilityService.getMySlotsByEmail(principal.getName()));
    }
    // Patient View: Get only the available slots for a specific doctor
    @GetMapping("/view/{doctorId}")
    public ResponseEntity<List<Availability>> viewAvailableSlots(@PathVariable Long doctorId) {
        return ResponseEntity.ok(availabilityService.getAvailableSlotsForPatient(doctorId));
    }
}