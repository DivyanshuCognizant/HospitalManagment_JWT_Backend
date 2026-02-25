package com.example.HealthCareManagement.repository;

import com.example.HealthCareManagement.entity.MedicalHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface MedicalHistoryRepository extends JpaRepository<MedicalHistory, Long> {
    List<MedicalHistory> findByPatientId(Long patientId);
    void deleteByPatientId(Long patientId);
    void deleteByDoctorId(Long doctorId);
}