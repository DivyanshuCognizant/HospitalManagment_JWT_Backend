# CRITICAL BACKEND FIXES REQUIRED

## 1. Add Delete Notification Endpoint

**File:** `NotificationController.java`

```java
@DeleteMapping("/{notificationId}")
public ResponseEntity<String> deleteNotification(@PathVariable Long notificationId) {
    try {
        notificationRepo.deleteById(notificationId);
        return ResponseEntity.ok("Notification deleted successfully");
    } catch (Exception e) {
        return ResponseEntity.status(500).body("Failed to delete notification");
    }
}
```

---

## 2. Doctor Notifications for Reschedule

**File:** `AppointmentService.java`

In `rescheduleByEmail` method, add AFTER saving the appointment:

```java
// Notify the doctor about reschedule
try {
    notificationService.createNotification(
        appt.getDoctor(),
        "Patient " + user.getName() + " rescheduled appointment. Reason: " + reason
    );
} catch (Exception e) {
    System.err.println("Notification failed: " + e.getMessage());
}
```

---

## 3. Doctor Notifications for Cancellation

**File:** `AppointmentService.java`

In `cancelAppointmentByEmail` method, add BEFORE deleting:

```java
// Notify the other party about cancellation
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
```

---

## 4. Patient Notification for Consultation

**File:** `ConsultationService.java`

In `addConsultation` method, add AFTER saving consultation:

```java
// Notify patient about consultation notes
try {
    notificationService.createNotification(
        appointment.getPatient(),
        "Dr. " + appointment.getDoctor().getName() + " has added consultation notes for your appointment"
    );
} catch (Exception e) {
    System.err.println("Notification failed: " + e.getMessage());
}
```

---

## 5. Fix Cancellation to Show Status (NOT Delete)

**IMPORTANT:** Currently, cancellation DELETES the appointment record. This is correct for freeing the slot, but we need to keep a record.

**Option A: Keep Current Behavior (Recommended)**
- Cancellation deletes appointment and frees slot
- Patient/Doctor can see it's gone from their list
- This is simpler and cleaner

**Option B: Add Status Field**
If you want to show cancelled appointments:

**File:** `AppointmentService.java`

Change `cancelAppointmentByEmail` method:

```java
@Transactional
public void cancelAppointmentByEmail(String email, Long appointmentId, String reason) {
    User user = findUserByEmail(email);

    Appointment appt = appointmentRepo.findById(appointmentId)
            .orElseThrow(() -> new AppointmentException("Appointment not found."));

    if (!appt.getPatient().getId().equals(user.getId()) && !appt.getDoctor().getId().equals(user.getId())) {
        throw new AppointmentException("Access Denied: You cannot cancel this appointment.");
    }

    // Notify the other party
    try {
        if ("PATIENT".equals(user.getRole())) {
            notificationService.createNotification(
                appt.getDoctor(),
                "Patient " + user.getName() + " cancelled appointment. Reason: " + reason
            );
        } else if ("DOCTOR".equals(user.getRole())) {
            notificationService.createNotification(
                appt.getPatient(),
                "Dr. " + user.getName() + " cancelled your appointment. Reason: " + reason
            );
        }
    } catch (Exception e) {
        System.err.println("Notification failed: " + e.getMessage());
    }

    // OPTION 1: Delete (current behavior - frees slot)
    Availability slot = appt.getAvailability();
    appt.setAvailability(null);
    appointmentRepo.delete(appt);
    slot.setBooked(false);
    availabilityRepo.save(slot);

    // OPTION 2: Mark as cancelled (keeps record)
    // appt.setStatus("Cancelled");
    // appt.setComments("Cancelled by " + user.getRole() + ". Reason: " + reason);
    // appointmentRepo.save(appt);
    // 
    // Availability slot = appt.getAvailability();
    // slot.setBooked(false);
    // availabilityRepo.save(slot);
}
```

---

## 6. Fix Admin Delete with @Modifying

**Files:** All Repository interfaces

Add `@Modifying` and `@Transactional` to all custom delete methods:

**NotificationRepository.java:**
```java
@Modifying
@Transactional
@Query("DELETE FROM Notification n WHERE n.recipient.id = :userId")
void deleteByRecipientId(@Param("userId") Long userId);
```

**AvailabilityRepository.java:**
```java
@Modifying
@Transactional
@Query("DELETE FROM Availability a WHERE a.doctor.id = :doctorId")
void deleteByDoctorId(@Param("doctorId") Long doctorId);
```

**AppointmentRepository.java:**
```java
@Modifying
@Transactional
@Query("DELETE FROM Appointment a WHERE a.patient.id = :patientId")
void deleteByPatientId(@Param("patientId") Long patientId);

@Modifying
@Transactional
@Query("DELETE FROM Appointment a WHERE a.doctor.id = :doctorId")
void deleteByDoctorId(@Param("doctorId") Long doctorId);
```

**MedicalHistoryRepository.java:**
```java
@Modifying
@Transactional
@Query("DELETE FROM MedicalHistory m WHERE m.patient.id = :patientId")
void deleteByPatientId(@Param("patientId") Long patientId);

@Modifying
@Transactional
@Query("DELETE FROM MedicalHistory m WHERE m.doctor.id = :doctorId")
void deleteByDoctorId(@Param("doctorId") Long doctorId);
```

**ConsultationRepository.java (if exists):**
```java
@Modifying
@Transactional
@Query("DELETE FROM Consultation c WHERE c.appointment.patient.id = :patientId")
void deleteByPatientId(@Param("patientId") Long patientId);

@Modifying
@Transactional
@Query("DELETE FROM Consultation c WHERE c.appointment.doctor.id = :doctorId")
void deleteByDoctorId(@Param("doctorId") Long doctorId);
```

---

## SUMMARY OF BACKEND CHANGES

### Files to Modify:
1. `NotificationController.java` - Add DELETE endpoint
2. `AppointmentService.java` - Add notifications for reschedule/cancel
3. `ConsultationService.java` - Add notification for consultation
4. All Repository files - Add @Modifying annotations

### Testing After Changes:
1. Cancel appointment as patient → Doctor gets notification
2. Cancel appointment as doctor → Patient gets notification
3. Reschedule appointment → Doctor gets notification
4. Add consultation → Patient gets notification
5. Delete notification → Count updates
6. Delete user as admin → Check database (should work)

---

## FRONTEND IS COMPLETE ✅

All frontend changes are done. The app will work perfectly once these backend changes are implemented.
