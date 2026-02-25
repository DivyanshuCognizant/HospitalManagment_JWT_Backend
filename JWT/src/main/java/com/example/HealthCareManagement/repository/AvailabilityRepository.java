package com.example.HealthCareManagement.repository;

import com.example.HealthCareManagement.entity.Availability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface AvailabilityRepository extends JpaRepository<Availability, Long> {
    List<Availability> findByDoctorIdAndIsBookedFalse(Long doctorId);
    List<Availability> findByDoctorIdAndAvailableDate(Long doctorId, LocalDate availableDate);
    List<Availability> findByDoctorId(Long doctorId);
    void deleteByDoctorId(Long doctorId);
}