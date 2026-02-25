package com.example.HealthCareManagement.controller;

import com.example.HealthCareManagement.entity.Appointment;
import com.example.HealthCareManagement.entity.User;
import com.example.HealthCareManagement.repository.AppointmentRepository;
import com.example.HealthCareManagement.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/doctor")
public class DoctorStatsController {
    
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    
    public DoctorStatsController(AppointmentRepository appointmentRepository, 
                                 UserRepository userRepository) {
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
    }
    
    @GetMapping("/appointment-stats")
    public ResponseEntity<Map<String, Integer>> getAppointmentStats(Principal principal) {
        User doctor = userRepository.findByEmail(principal.getName())
            .orElseThrow(() -> new RuntimeException("Doctor not found"));
        
        List<Appointment> appointments = appointmentRepository.findByDoctorId(doctor.getId());
        
        Map<String, Integer> stats = new HashMap<>();
        stats.put("total", appointments.size());
        stats.put("completed", (int) appointments.stream()
            .filter(a -> "Completed".equalsIgnoreCase(a.getStatus()))
            .count());
        stats.put("scheduled", (int) appointments.stream()
            .filter(a -> "Scheduled".equalsIgnoreCase(a.getStatus()))
            .count());
        stats.put("rescheduled", (int) appointments.stream()
            .filter(a -> "Rescheduled".equalsIgnoreCase(a.getStatus()))
            .count());
        stats.put("cancelled", (int) appointments.stream()
            .filter(a -> "Cancelled".equalsIgnoreCase(a.getStatus()))
            .count());
        
        return ResponseEntity.ok(stats);
    }
}
