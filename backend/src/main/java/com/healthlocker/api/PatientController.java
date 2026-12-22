package com.healthlocker.api;

import com.healthlocker.patient.PatientProfile;
import com.healthlocker.patient.PatientRepository;
import com.healthlocker.records.MedicalRecordRepository;
import com.healthlocker.user.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients")
public class PatientController {
    private final PatientRepository patients;
    private final MedicalRecordRepository records;
    private final UserRepository users;

    public PatientController(PatientRepository patients, MedicalRecordRepository records, UserRepository users) {
        this.patients=patients; this.records=records; this.users=users;
    }

    @GetMapping("/me")
    public Map<String,Object> me(Authentication authentication) {
        var user=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        var patient=patients.findByUserId(user.getId()).orElseThrow();
        return Map.of("id",patient.getId(),"healthLockerId",patient.getHealthLockerId(),
                "fullName",user.getFullName(),"identityVerified",true,"emergencyProfileActive",patient.isEmergencyProfileActive());
    }

    @GetMapping("/me/dashboard")
    public Map<String,Object> dashboard(Authentication authentication) {
        var user=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        var patient=patients.findByUserId(user.getId()).orElseThrow();
        return Map.of("fullName",user.getFullName(),"healthLockerId",patient.getHealthLockerId(),
                "recordCount",records.findByPatientIdOrderByCreatedAtDesc(patient.getId()).size(),
                "pendingAccessRequests",0,"emergencyProfileActive",patient.isEmergencyProfileActive());
    }

    @GetMapping("/{id}/summary")
    public Map<String,Object> summary(@PathVariable UUID id, Authentication authentication) {
        var user=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        boolean emergency=user.getRole().name().equals("EMERGENCY_RESPONDER");
        boolean provider=user.getRole().name().equals("DOCTOR") || user.getRole().name().equals("HOSPITAL_ADMIN");
        if (!emergency && !provider) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        var patient=patients.findById(id).orElseThrow();
        return Map.of("healthLockerId",patient.getHealthLockerId(),"identityVerified",true,
                "emergencyProfileActive",patient.isEmergencyProfileActive());
    }
}
