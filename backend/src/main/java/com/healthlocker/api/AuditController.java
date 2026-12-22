package com.healthlocker.api;

import com.healthlocker.audit.AuditRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit")
public class AuditController {
    private final AuditRepository audit;
    public AuditController(AuditRepository audit) { this.audit=audit; }

    @GetMapping("/me")
    public Object me(Authentication authentication) {
        return audit.findAll().stream()
                .filter(event -> event.getActorEmail().equalsIgnoreCase(authentication.getName()))
                .toList();
    }
}
