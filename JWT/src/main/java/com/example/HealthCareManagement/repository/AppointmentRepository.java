package com.example.HealthCareManagement.repository;

import com.example.HealthCareManagement.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByPatientId(Long patientId);
    List<Appointment> findByDoctorId(Long doctorId);
    void deleteByPatientId(Long patientId);
    void deleteByDoctorId(Long doctorId);
}