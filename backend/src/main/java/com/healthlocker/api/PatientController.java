package com.healthlocker.api;

import com.healthlocker.patient.PatientProfile;
import com.healthlocker.patient.PatientRepository;
import com.healthlocker.records.MedicalRecordRepository;
import com.healthlocker.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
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

    public record PatientProfileResponse(String healthLockerId, String fullName, String email,
                                         String bloodGroup, String emergencyContactName,
                                         String emergencyContactPhone, boolean emergencyProfileActive) {}
    public record UpdatePatientProfileRequest(@Size(max=10) String bloodGroup,
                                             @Size(max=255) String emergencyContactName,
                                             @Size(max=30) String emergencyContactPhone) {}

    @GetMapping("/me")
    public PatientProfileResponse me(Authentication authentication) {
        var user=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        var patient=patients.findByUserId(user.getId()).orElseThrow();
        return toResponse(patient);
    }

    @PutMapping("/me")
    public PatientProfileResponse update(@RequestBody @Valid UpdatePatientProfileRequest request,
                                         Authentication authentication) {
        var user=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        var patient=patients.findByUserId(user.getId()).orElseThrow();
        patient.setBloodGroup(clean(request.bloodGroup()));
        patient.setEmergencyContactName(clean(request.emergencyContactName()));
        patient.setEmergencyContactPhone(clean(request.emergencyContactPhone()));
        return toResponse(patients.save(patient));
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

    private PatientProfileResponse toResponse(PatientProfile patient) {
        var user=patient.getUser();
        return new PatientProfileResponse(patient.getHealthLockerId(),user.getFullName(),user.getEmail(),
                patient.getBloodGroup(),patient.getEmergencyContactName(),patient.getEmergencyContactPhone(),
                patient.isEmergencyProfileActive());
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
