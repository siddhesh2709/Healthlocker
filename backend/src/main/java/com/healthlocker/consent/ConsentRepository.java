package com.healthlocker.consent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;
public interface ConsentRepository extends JpaRepository<ConsentRequest, UUID> {
    List<ConsentRequest> findByPatientId(UUID patientId);
    List<ConsentRequest> findByRequesterId(UUID requesterId);
}
