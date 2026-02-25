package com.example.HealthCareManagement.service;

import com.example.HealthCareManagement.entity.User;
import com.example.HealthCareManagement.exception.AppointmentException;
import com.example.HealthCareManagement.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepo, PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }


    /**
     * REGISTER: Implements the @apollo.com domain check and sets approval status.
     */
    @Transactional
    public User register(User user) {
        if (user.getEmail() == null || user.getEmail().isEmpty()) {
            throw new AppointmentException("Email cannot be empty.");
        }

        String cleanEmail = user.getEmail().trim().toLowerCase();

        // --- APOLLO DOMAIN LOGIC ---
        if (cleanEmail.endsWith("@apollo.com")) {
            user.setRole("DOCTOR");
            user.setEnabled(false); // Doctors start as PENDING
        } else {
            user.setRole("PATIENT");
            user.setEnabled(true);  // Patients are auto-approved
        }

        if (userRepo.findByEmail(cleanEmail).isPresent()) {
            throw new AppointmentException("User with this email already exists.");
        }

        if (user.getPasswordHash() == null || user.getPasswordHash().trim().length() < 6) {
            throw new AppointmentException("Password must be at least 6 characters long.");
        }

        user.setEmail(cleanEmail);
        user.setPasswordHash(passwordEncoder.encode(user.getPasswordHash().trim()));

        return userRepo.save(user);
    }

    /**
     * LOGIN: Validates credentials and checks Admin Approval status.
     */
    public User login(String email, String password) {
        if (email == null || password == null) {
            throw new AppointmentException("Email and password are required.");
        }


        User user = userRepo.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new AppointmentException("Invalid credentials."));

        // --- ACCOUNT STATUS CHECK ---
        if (!user.isEnabled()) {
            throw new AppointmentException("Account pending Admin approval. Please contact support.");
        }

        if (!passwordEncoder.matches(password.trim(), user.getPasswordHash())) {
            throw new AppointmentException("Invalid credentials.");
        }

        return user;
    }

    /**
     * CHANGE PASSWORD: Based on User ID (Internal Security Module).
     */
    @Transactional
    public void changePassword(Long userId, String oldPass, String newPass) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new AppointmentException("User not found."));

        if (!passwordEncoder.matches(oldPass.trim(), user.getPasswordHash())) {
            throw new AppointmentException("Current password provided is incorrect.");
        }

        if (newPass == null || newPass.trim().length() < 6) {
            throw new AppointmentException("New password must be at least 6 characters long.");
        }

        user.setPasswordHash(passwordEncoder.encode(newPass.trim()));
        userRepo.save(user);
    }

    /**
     * UPDATE DOCTOR PROFILE: Manual mapping to prevent data loss.
     */
    @Transactional
    public User updateDoctorByEmail(String email, User newData) {
        User existingDoctor = userRepo.findByEmail(email)
                .orElseThrow(() -> new AppointmentException("Doctor not found with email: " + email));

        if (newData.getName() != null) existingDoctor.setName(newData.getName());
        if (newData.getSpecialization() != null) existingDoctor.setSpecialization(newData.getSpecialization());
        if (newData.getExperienceYears() != null) existingDoctor.setExperienceYears(newData.getExperienceYears());
        if (newData.getPhone() != null) existingDoctor.setPhone(newData.getPhone());
        if (newData.getBio() != null) existingDoctor.setBio(newData.getBio());
        if (newData.getProfileImage() != null) existingDoctor.setProfileImage(newData.getProfileImage());

        return userRepo.saveAndFlush(existingDoctor);
    }

    /**
     * UPDATE PATIENT PROFILE: Ensures immediate DB synchronization.
     */
    @Transactional
    public User updatePatientByEmail(String email, User newData) {
        User existingPatient = userRepo.findByEmail(email)
                .orElseThrow(() -> new AppointmentException("Patient not found with email: " + email));

        if (newData.getName() != null) existingPatient.setName(newData.getName());
        if (newData.getPhone() != null) existingPatient.setPhone(newData.getPhone());
        if (newData.getMedicalHistory() != null) existingPatient.setMedicalHistory(newData.getMedicalHistory());
        if (newData.getBloodGroup() != null) existingPatient.setBloodGroup(newData.getBloodGroup());
        if (newData.getGender() != null) existingPatient.setGender(newData.getGender());
        if (newData.getDateOfBirth() != null) existingPatient.setDateOfBirth(newData.getDateOfBirth());
        if (newData.getProfileImage() != null) existingPatient.setProfileImage(newData.getProfileImage());

        return userRepo.saveAndFlush(existingPatient);
    }

    /**
     * ADMIN ACTION: Enable/Approve User.
     */
    @Transactional
    public void approveUser(Long id) {
        User user = userRepo.findById(id)
                .orElseThrow(() -> new AppointmentException("User ID " + id + " not found."));
        user.setEnabled(true);
        userRepo.save(user);
    }
    // Inside AuthService.java

    /**
     * GET CURRENT USER: Finds user details based on the email extracted from the Token.
     */
    //added for frontend
    public User getUserByEmail(String email) {
        return userRepo.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new AppointmentException("User profile not found."));
    }
}