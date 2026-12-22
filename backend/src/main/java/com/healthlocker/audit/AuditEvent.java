package com.healthlocker.audit;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="audit_logs")
public class AuditEvent {
    @Id @GeneratedValue(strategy=GenerationType.UUID)
    private UUID id;
    @Column(nullable=false)
    private String actorEmail;
    @Column(nullable=false)
    private String action;
    private String resourceType;
    private String resourceId;
    private String outcome;
    private Instant createdAt=Instant.now();

    public AuditEvent() {}
    public AuditEvent(String actorEmail,String action,String resourceType,String resourceId,String outcome) {
        this.actorEmail=actorEmail; this.action=action; this.resourceType=resourceType; this.resourceId=resourceId; this.outcome=outcome;
    }
    public UUID getId() { return id; }
    public String getActorEmail() { return actorEmail; }
    public String getAction() { return action; }
    public String getResourceType() { return resourceType; }
    public String getResourceId() { return resourceId; }
    public String getOutcome() { return outcome; }
    public Instant getCreatedAt() { return createdAt; }
}
