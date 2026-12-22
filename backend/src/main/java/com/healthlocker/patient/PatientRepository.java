package com.healthlocker.patient;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface PatientRepository extends JpaRepository<PatientProfile, UUID> {
    Optional<PatientProfile> findByUserId(UUID userId);
    Optional<PatientProfile> findByHealthLockerId(String healthLockerId);
}
