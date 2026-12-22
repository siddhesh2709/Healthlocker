package com.healthlocker.api;

import com.healthlocker.patient.PatientRepository;
import com.healthlocker.records.MedicalRecord;
import com.healthlocker.records.MedicalRecordRepository;
import com.healthlocker.records.VerificationState;
import com.healthlocker.user.UserRepository;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/records")
public class RecordController {
    private final PatientRepository patients;
    private final MedicalRecordRepository records;
    private final UserRepository users;

    public RecordController(PatientRepository patients,MedicalRecordRepository records,UserRepository users) {
        this.patients=patients; this.records=records; this.users=users;
    }

    public record CreateRecord(@NotBlank String title,@NotBlank String category,String organizationName,String doctorName) {}

    @PostMapping
    public MedicalRecord create(@RequestBody CreateRecord request,Authentication authentication) {
        var user=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        var patient=patients.findByUserId(user.getId()).orElseThrow();
        var record=new MedicalRecord();
        record.setPatient(patient); record.setCreatedBy(user); record.setTitle(request.title());
        record.setCategory(request.category()); record.setOrganizationName(request.organizationName());
        record.setDoctorName(request.doctorName()); record.setVerificationState(VerificationState.PATIENT_UPLOADED);
        record.setStorageKey("local://"+UUID.randomUUID());
        return records.save(record);
    }

    @GetMapping
    public List<MedicalRecord> list(Authentication authentication) {
        var user=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        var patient=patients.findByUserId(user.getId()).orElseThrow();
        return records.findByPatientIdOrderByCreatedAtDesc(patient.getId());
    }

    @GetMapping("/{id}")
    public MedicalRecord get(@PathVariable UUID id,Authentication authentication) {
        var user=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        var record=records.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!record.getPatient().getUser().getId().equals(user.getId())
                && !user.getRole().name().equals("DOCTOR")
                && !user.getRole().name().equals("HOSPITAL_ADMIN")
                && !user.getRole().name().equals("EMERGENCY_RESPONDER")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return record;
    }
}
