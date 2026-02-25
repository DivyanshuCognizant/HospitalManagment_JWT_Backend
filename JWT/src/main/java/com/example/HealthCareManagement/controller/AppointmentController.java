package com.example.HealthCareManagement.controller;

import com.example.HealthCareManagement.entity.Appointment;
import com.example.HealthCareManagement.entity.MedicalHistory;
import com.example.HealthCareManagement.service.AppointmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    // 1. Book Appointment (Uses Principal for Patient Identity)
    @PostMapping("/book/{slotId}")
    public ResponseEntity<Appointment> book(
            Principal principal,
            @PathVariable Long slotId,
            @RequestParam(required = false) String comment) {

        return ResponseEntity.ok(appointmentService.bookAppointmentByEmail(principal.getName(), slotId, comment));
    }

    // 2. Cancel Appointment
    @PutMapping("/cancel/{appointmentId}")
    public ResponseEntity<String> cancel(
            Principal principal,
            @PathVariable Long appointmentId,
            @RequestParam String reason) {
        appointmentService.cancelAppointmentByEmail(principal.getName(), appointmentId, reason);
        return ResponseEntity.ok("Appointment cancelled and slot is now free.");
    }

    // 3. Reschedule Appointment
    @PutMapping("/reschedule/{appointmentId}/{newSlotId}")
    public ResponseEntity<Appointment> reschedule(
            Principal principal,
            @PathVariable Long appointmentId,
            @PathVariable Long newSlotId,
            @RequestParam String reason) {
        return ResponseEntity.ok(appointmentService.rescheduleByEmail(principal.getName(), appointmentId, newSlotId, reason));
    }

    // 4. View My Schedule (Patient View)
    @GetMapping("/my-appointments/patient")
    public ResponseEntity<List<Appointment>> getPatientAppts(Principal principal) {
        return ResponseEntity.ok(appointmentService.getPatientAppointmentsByEmail(principal.getName()));
    }

    // 5. View My Schedule (Doctor View)
    @GetMapping("/my-appointments/doctor")
    public ResponseEntity<List<Appointment>> getDoctorAppts(Principal principal) {
        return ResponseEntity.ok(appointmentService.getDoctorAppointmentsByEmail(principal.getName()));
    }

    // 6. Complete Appointment & Record History (Doctor Only)
    @PutMapping("/complete/{appointmentId}")
    public ResponseEntity<MedicalHistory> complete(
            Principal principal,
            @PathVariable Long appointmentId,
            @RequestParam String diagnosis,
            @RequestParam String treatment) {
        return ResponseEntity.ok(appointmentService.completeAppointmentByEmail(principal.getName(), appointmentId, diagnosis, treatment));
    }

    // 7. View Patient Medical History (Patient views their own, or Doctor views specific patient)
    @GetMapping("/history/{patientId}")
    public ResponseEntity<List<MedicalHistory>> getHistory(
            Principal principal,
            @PathVariable Long patientId) {
        return ResponseEntity.ok(appointmentService.getPatientHistoryWithAccess(principal.getName(), patientId));
    }

    @GetMapping("/history")
    public ResponseEntity<List<MedicalHistory>> getAllHistory() {
        return ResponseEntity.ok(appointmentService.getAllHistory());
    }
}