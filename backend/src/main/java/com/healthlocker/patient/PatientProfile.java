package com.healthlocker.patient;

import com.healthlocker.user.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "patient_profiles")
public class PatientProfile {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @OneToOne(optional = false) @JoinColumn(name = "user_id", unique = true)
    private UserAccount user;
    @Column(nullable = false, unique = true)
    private String healthLockerId;
    private String bloodGroup;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private boolean emergencyProfileActive = true;
    private Instant createdAt = Instant.now();

    public UUID getId() { return id; }
    public UserAccount getUser() { return user; }
    public void setUser(UserAccount user) { this.user = user; }
    public String getHealthLockerId() { return healthLockerId; }
    public void setHealthLockerId(String healthLockerId) { this.healthLockerId = healthLockerId; }
    public String getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(String bloodGroup) { this.bloodGroup = bloodGroup; }
    public String getEmergencyContactName() { return emergencyContactName; }
    public void setEmergencyContactName(String emergencyContactName) { this.emergencyContactName = emergencyContactName; }
    public String getEmergencyContactPhone() { return emergencyContactPhone; }
    public void setEmergencyContactPhone(String emergencyContactPhone) { this.emergencyContactPhone = emergencyContactPhone; }
    public boolean isEmergencyProfileActive() { return emergencyProfileActive; }
}
