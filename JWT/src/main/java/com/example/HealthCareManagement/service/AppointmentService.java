package com.example.HealthCareManagement.service;

import com.example.HealthCareManagement.entity.*;
import com.example.HealthCareManagement.exception.AppointmentException;
import com.example.HealthCareManagement.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepo;
    private final AvailabilityRepository availabilityRepo;
    private final UserRepository userRepo;
    private final MedicalHistoryRepository medicalHistoryRepo;
    private final NotificationService notificationService;

    public AppointmentService(AppointmentRepository appointmentRepo,
                              AvailabilityRepository availabilityRepo,
                              UserRepository userRepo,
                              MedicalHistoryRepository medicalHistoryRepo,
                              NotificationService notificationService) {
        this.appointmentRepo = appointmentRepo;
        this.availabilityRepo = availabilityRepo;
        this.userRepo = userRepo;
        this.medicalHistoryRepo = medicalHistoryRepo;
        this.notificationService = notificationService;
    }

    // Helper method to find user by email safely
    private User findUserByEmail(String email) {
        return userRepo.findByEmail(email)
                .orElseThrow(() -> new AppointmentException("User not found with email: " + email));
    }

    @Transactional
    public Appointment bookAppointmentByEmail(String email, Long slotId, String initialComment) {
        User patient = findUserByEmail(email);

        Availability slot = availabilityRepo.findById(slotId)
                .orElseThrow(() -> new AppointmentException("Slot not found."));

        if (slot.isBooked()) {
            throw new AppointmentException("This slot is already booked.");
        }

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(slot.getDoctor());
        appointment.setAvailability(slot);
        appointment.setStatus("Scheduled");
        appointment.setCreatedAt(LocalDateTime.now());
        appointment.setComments("Booking Note: " + (initialComment != null ? initialComment : "N/A"));

        slot.setBooked(true);
        availabilityRepo.save(slot);

        Appointment savedAppt = appointmentRepo.save(appointment);

        try {
            notificationService.createNotification(patient, "Booking confirmed with Dr. " + slot.getDoctor().getName());
            notificationService.createNotification(slot.getDoctor(), "New booking from patient: " + patient.getName());
        } catch (Exception e) {
            System.err.println("Notification failed: " + e.getMessage());
        }

        return savedAppt;
    }

    @Transactional
    public void cancelAppointmentByEmail(String email, Long appointmentId, String reason) {
        User user = findUserByEmail(email);

        Appointment appt = appointmentRepo.findById(appointmentId)
                .orElseThrow(() -> new AppointmentException("Appointment not found."));

        if (!appt.getPatient().getId().equals(user.getId()) && !appt.getDoctor().getId().equals(user.getId())) {
            throw new AppointmentException("Access Denied: You cannot cancel this appointment.");
        }

        // Send notifications before deleting
        try {
            if ("PATIENT".equals(user.getRole())) {
                // Patient cancelled - notify doctor
                notificationService.createNotification(
                    appt.getDoctor(),
                    "Patient " + user.getName() + " cancelled appointment. Reason: " + reason
                );
            } else if ("DOCTOR".equals(user.getRole())) {
                // Doctor cancelled - notify patient
                notificationService.createNotification(
                    appt.getPatient(),
                    "Dr. " + user.getName() + " cancelled your appointment. Reason: " + reason
                );
            }
        } catch (Exception e) {
            System.err.println("Notification failed: " + e.getMessage());
        }

        Availability slot = appt.getAvailability();
        appt.setAvailability(null);

        appointmentRepo.delete(appt);

        slot.setBooked(false);
        availabilityRepo.save(slot);
    }

    @Transactional
    public Appointment rescheduleByEmail(String email, Long appointmentId, Long newSlotId, String reason) {
        User user = findUserByEmail(email);

        Appointment appt = appointmentRepo.findById(appointmentId)
                .orElseThrow(() -> new AppointmentException("Appointment not found."));

        Availability newSlot = availabilityRepo.findById(newSlotId)
                .orElseThrow(() -> new AppointmentException("New slot not found."));

        if (newSlot.isBooked()) throw new AppointmentException("New slot taken.");

        // Release old slot
        appt.getAvailability().setBooked(false);
        availabilityRepo.save(appt.getAvailability());

        // Book new slot
        newSlot.setBooked(true);
        availabilityRepo.save(newSlot);

        appt.setAvailability(newSlot);
        appt.setComments("Rescheduled. Reason: " + reason);
        Appointment savedAppt = appointmentRepo.save(appt);

        // Send notification to doctor
        try {
            notificationService.createNotification(
                appt.getDoctor(),
                "Patient " + user.getName() + " rescheduled appointment. Reason: " + reason
            );
        } catch (Exception e) {
            System.err.println("Notification failed: " + e.getMessage());
        }

        return savedAppt;
    }

    @Transactional
    public MedicalHistory completeAppointmentByEmail(String email, Long appointmentId, String diagnosis, String treatment) {
        User doctor = findUserByEmail(email);

        Appointment appt = appointmentRepo.findById(appointmentId)
                .orElseThrow(() -> new AppointmentException("Appointment not found."));

        if (!appt.getDoctor().getId().equals(doctor.getId())) {
            throw new AppointmentException("Access Denied: Only the assigned doctor can complete this visit.");
        }

        appt.setStatus("Completed");
        appointmentRepo.save(appt);

        MedicalHistory history = new MedicalHistory();
        history.setPatient(appt.getPatient());
        history.setDoctor(doctor);
        history.setDiagnosis(diagnosis);
        history.setTreatment(treatment);
        history.setDateOfVisit(LocalDate.now());

        return medicalHistoryRepo.save(history);
    }

    public List<Appointment> getPatientAppointmentsByEmail(String email) {
        User patient = findUserByEmail(email);
        return appointmentRepo.findByPatientId(patient.getId());
    }

    public List<Appointment> getDoctorAppointmentsByEmail(String email) {
        User doctor = findUserByEmail(email);
        return appointmentRepo.findByDoctorId(doctor.getId());
    }

    public List<MedicalHistory> getPatientHistory(Long patientId) {
        return medicalHistoryRepo.findByPatientId(patientId);
    }

    public List<MedicalHistory> getPatientHistoryWithAccess(String email, Long patientId) {
        User user = findUserByEmail(email);

        // Admin and Doctor can view any patient's history
        if ("ADMIN".equals(user.getRole()) || "DOCTOR".equals(user.getRole())) {
            return medicalHistoryRepo.findByPatientId(patientId);
        }

        // Patient can only view their own history
        if (!user.getId().equals(patientId)) {
            throw new AppointmentException("Access Denied: You can only view your own medical history.");
        }
        return medicalHistoryRepo.findByPatientId(patientId);
    }

    public List<MedicalHistory> getAllHistory() {
        return medicalHistoryRepo.findAll();
    }
}