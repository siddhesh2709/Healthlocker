package com.healthlocker.api;

import com.healthlocker.audit.AuditEvent;
import com.healthlocker.audit.AuditRepository;
import com.healthlocker.emergency.EmergencyToken;
import com.healthlocker.emergency.EmergencyTokenRepository;
import com.healthlocker.patient.PatientRepository;
import com.healthlocker.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/emergency")
public class EmergencyController {
    private final EmergencyTokenRepository tokens;
    private final PatientRepository patients;
    private final UserRepository users;
    private final AuditRepository audit;
    private final SecureRandom random=new SecureRandom();

    public EmergencyController(EmergencyTokenRepository tokens,PatientRepository patients,UserRepository users,AuditRepository audit) {
        this.tokens=tokens; this.patients=patients; this.users=users; this.audit=audit;
    }

    public record QrResponse(String credentialId,String expiresAt) {}
    public record IdentifyRequest(String credentialId,String emergencyReason) {}

    @PostMapping("/qr")
    public QrResponse generateQr(Authentication authentication) {
        var user=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        var patient=patients.findByUserId(user.getId()).orElseThrow();
        byte[] bytes=new byte[32]; random.nextBytes(bytes);
        String credential=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        var token=new EmergencyToken();
        token.setPatient(patient); token.setTokenHash(hash(credential));
        token.setExpiresAt(Instant.now().plusSeconds(30L*24*60*60));
        tokens.save(token);
        audit.save(new AuditEvent(user.getEmail(),"EMERGENCY_QR_GENERATED","PATIENT",patient.getId().toString(),"SUCCESS"));
        return new QrResponse(credential,token.getExpiresAt().toString());
    }

    @PostMapping("/identify")
    public Map<String,Object> identify(@RequestBody IdentifyRequest request,Authentication authentication) {
        var responder=users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        if (!responder.getRole().name().equals("EMERGENCY_RESPONDER")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Authorised responder account required");
        }
        var token=tokens.findByTokenHash(hash(request.credentialId())).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Invalid emergency credential"));
        if (token.isRevoked()) throw new ResponseStatusException(HttpStatus.GONE,"Emergency credential revoked");
        if (Instant.now().isAfter(token.getExpiresAt())) throw new ResponseStatusException(HttpStatus.GONE,"Emergency credential expired");
        var patient=token.getPatient();
        audit.save(new AuditEvent(responder.getEmail(),"EMERGENCY_IDENTIFY","PATIENT",patient.getId().toString(),"SUCCESS"));
        return Map.of("patientId",patient.getId(),"healthLockerId",patient.getHealthLockerId(),
                "identityVerified",true,"bloodGroup",patient.getBloodGroup()==null?"Not provided":patient.getBloodGroup(),
                "emergencyContact",patient.getEmergencyContactName()==null?"Not provided":patient.getEmergencyContactName(),
                "accessExpiresMinutes",30);
    }

    private String hash(String credential) {
        try {
            var digest=MessageDigest.getInstance("SHA-256").digest(credential.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch(Exception e) {
            throw new IllegalStateException("Unable to hash emergency credential",e);
        }
    }
}
