package com.example.HealthCareManagement.service;

import com.example.HealthCareManagement.dto.AvailabilityDTO;
import com.example.HealthCareManagement.entity.Availability;
import com.example.HealthCareManagement.entity.User;
import com.example.HealthCareManagement.exception.AppointmentException;
import com.example.HealthCareManagement.repository.AvailabilityRepository;
import com.example.HealthCareManagement.repository.UserRepository;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
public class AvailabilityService {

    private final AvailabilityRepository availabilityRepo;
    private final UserRepository userRepo;

    public AvailabilityService(AvailabilityRepository availabilityRepo, UserRepository userRepo) {
        this.availabilityRepo = availabilityRepo;
        this.userRepo = userRepo;
    }

    public List<Availability> addBulkAvailabilityByEmail(String email, List<AvailabilityDTO> dtos) {
        // Identify the user based on the secure JWT identity
        User doctor = userRepo.findByEmail(email)
                .orElseThrow(() -> new AppointmentException("Doctor not found for email: " + email));

        if (!"DOCTOR".equalsIgnoreCase(doctor.getRole().toString())) {
            throw new AppointmentException("Access Denied: Only Doctors can manage slots.");
        }

        List<Availability> savedSlots = new ArrayList<>();
        for (AvailabilityDTO dto : dtos) {
            // Check overlaps
            List<Availability> existingSlots = availabilityRepo.findByDoctorIdAndAvailableDate(doctor.getId(), dto.getAvailableDate());
            for (Availability existing : existingSlots) {
                if (dto.getStartTime().isBefore(existing.getEndTime()) && existing.getStartTime().isBefore(dto.getEndTime())) {
                    throw new AppointmentException("Overlap detected for date " + dto.getAvailableDate());
                }
            }

            Availability availability = new Availability();
            availability.setDoctor(doctor);
            availability.setAvailableDate(dto.getAvailableDate());
            availability.setStartTime(dto.getStartTime());
            availability.setEndTime(dto.getEndTime());
            availability.setBooked(false);
            savedSlots.add(availabilityRepo.save(availability));
        }
        return savedSlots;
    }

    public List<Availability> getMySlotsByEmail(String email) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new AppointmentException("User not found."));
        return availabilityRepo.findByDoctorId(user.getId());
    }
    public List<User> getAllDoctors() {
        return userRepo.findByRole("DOCTOR");
    }
    public List<Availability> getAvailableSlotsForPatient(Long doctorId) {
        // We keep doctorId here because the Patient needs to pick WHICH doctor they are viewing
        List<Availability> slots = availabilityRepo.findByDoctorIdAndIsBookedFalse(doctorId);

        if (slots.isEmpty()) {
            throw new AppointmentException("No available slots found for this doctor.");
        }
        return slots;
    }
}