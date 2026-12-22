package com.healthlocker.emergency;

import com.healthlocker.patient.PatientProfile;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="emergency_tokens")
public class EmergencyToken {
    @Id @GeneratedValue(strategy=GenerationType.UUID)
    private UUID id;
    @ManyToOne(optional=false) @JoinColumn(name="patient_id")
    private PatientProfile patient;
    @Column(nullable=false, unique=true)
    private String tokenHash;
    private Instant expiresAt;
    private Instant createdAt=Instant.now();
    private boolean revoked;
    public UUID getId() { return id; }
    public PatientProfile getPatient() { return patient; }
    public void setPatient(PatientProfile patient) { this.patient=patient; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash=tokenHash; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt=expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isRevoked() { return revoked; }
    public void setRevoked(boolean revoked) { this.revoked=revoked; }
}
