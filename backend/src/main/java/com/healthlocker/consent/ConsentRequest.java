package com.healthlocker.consent;

import com.healthlocker.patient.PatientProfile;
import com.healthlocker.user.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "consent_requests")
public class ConsentRequest {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(optional=false) @JoinColumn(name="patient_id")
    private PatientProfile patient;
    @ManyToOne(optional=false) @JoinColumn(name="requester_id")
    private UserAccount requester;
    @Column(nullable=false)
    private String purpose;
    private String recordCategories;
    @Enumerated(EnumType.STRING)
    private ConsentStatus status = ConsentStatus.PENDING;
    private Instant expiresAt;
    private Instant createdAt = Instant.now();
    public UUID getId() { return id; }
    public PatientProfile getPatient() { return patient; }
    public void setPatient(PatientProfile patient) { this.patient=patient; }
    public UserAccount getRequester() { return requester; }
    public void setRequester(UserAccount requester) { this.requester=requester; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose=purpose; }
    public String getRecordCategories() { return recordCategories; }
    public void setRecordCategories(String recordCategories) { this.recordCategories=recordCategories; }
    public ConsentStatus getStatus() { return status; }
    public void setStatus(ConsentStatus status) { this.status=status; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt=expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
}
