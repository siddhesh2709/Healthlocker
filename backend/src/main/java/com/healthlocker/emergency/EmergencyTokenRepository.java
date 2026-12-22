package com.healthlocker.emergency;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;
public interface EmergencyTokenRepository extends JpaRepository<EmergencyToken, UUID> {
    Optional<EmergencyToken> findByTokenHash(String tokenHash);
}
