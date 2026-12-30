package com.healthlocker.records;

import com.healthlocker.patient.PatientProfile;
import com.healthlocker.user.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "medical_records")
public class MedicalRecord {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "patient_id")
    private PatientProfile patient;
    @ManyToOne(optional = false) @JoinColumn(name = "created_by")
    private UserAccount createdBy;
    @Column(nullable = false)
    private String title;
    @Column(nullable = false)
    private String category;
    private String organizationName;
    private String doctorName;
    private String storageKey;
    @Column(length = 255)
    private String fileName;
    @Column(length = 100)
    private String contentType;
    private Long fileSize;
    @Column(length = 2000)
    private String description;
    @Enumerated(EnumType.STRING)
    private VerificationState verificationState = VerificationState.PATIENT_UPLOADED;
    private Instant recordDate = Instant.now();
    private Instant createdAt = Instant.now();

    public UUID getId() { return id; }
    public PatientProfile getPatient() { return patient; }
    public void setPatient(PatientProfile patient) { this.patient = patient; }
    public UserAccount getCreatedBy() { return createdBy; }
    public void setCreatedBy(UserAccount createdBy) { this.createdBy = createdBy; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getOrganizationName() { return organizationName; }
    public void setOrganizationName(String organizationName) { this.organizationName = organizationName; }
    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public VerificationState getVerificationState() { return verificationState; }
    public void setVerificationState(VerificationState verificationState) { this.verificationState = verificationState; }
    public Instant getRecordDate() { return recordDate; }
    public void setRecordDate(Instant recordDate) { this.recordDate = recordDate; }
    public Instant getCreatedAt() { return createdAt; }
}
