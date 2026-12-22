package com.healthlocker.api;

import com.healthlocker.consent.*;
import com.healthlocker.patient.PatientRepository;
import com.healthlocker.user.UserRepository;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/consents")
public class ConsentController {
    private final ConsentRepository consents;
    private final PatientRepository patients;
    private final UserRepository users;

    public ConsentController(ConsentRepository consents,PatientRepository patients,UserRepository users) {
        this.consents=consents; this.patients=patients; this.users=users;
    }

    public record ConsentRequestDto(UUID patientId,@NotBlank String purpose,String recordCategories,Integer expiryHours) {}

    @PostMapping
    public ConsentRequest create(@RequestBody ConsentRequestDto dto,Authentication authentication) {
        var requester=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        var patient=patients.findById(dto.patientId()).orElseThrow();
        var request=new ConsentRequest();
        request.setRequester(requester); request.setPatient(patient); request.setPurpose(dto.purpose());
        request.setRecordCategories(dto.recordCategories());
        request.setExpiresAt(Instant.now().plus(dto.expiryHours()==null?24:dto.expiryHours(),ChronoUnit.HOURS));
        return consents.save(request);
    }

    @GetMapping("/pending")
    public List<ConsentRequest> pending(Authentication authentication) {
        var user=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        var patient=patients.findByUserId(user.getId()).orElseThrow();
        return consents.findByPatientId(patient.getId()).stream().filter(r -> r.getStatus()==ConsentStatus.PENDING).toList();
    }

    @GetMapping("/history")
    public List<ConsentRequest> history(Authentication authentication) {
        var user=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        var patient=patients.findByUserId(user.getId()).orElseThrow();
        return consents.findByPatientId(patient.getId());
    }

    @PostMapping("/{id}/{action}")
    public ConsentRequest action(@PathVariable UUID id,@PathVariable String action,Authentication authentication) {
        var user=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        var patient=patients.findByUserId(user.getId()).orElseThrow();
        var request=consents.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!request.getPatient().getId().equals(patient.getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        switch(action) {
            case "approve" -> request.setStatus(ConsentStatus.APPROVED);
            case "reject" -> request.setStatus(ConsentStatus.REJECTED);
            case "revoke" -> request.setStatus(ConsentStatus.REVOKED);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unknown consent action");
        }
        return consents.save(request);
    }
}
