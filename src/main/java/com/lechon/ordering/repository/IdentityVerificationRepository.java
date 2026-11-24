package com.lechon.ordering.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.lechon.ordering.entity.IdentityVerification;
import com.lechon.ordering.entity.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdentityVerificationRepository extends JpaRepository<IdentityVerification, UUID> {
    Optional<IdentityVerification> findFirstByUserIdOrderBySubmittedAtDesc(UUID userId);
    List<IdentityVerification> findByUserIdOrderBySubmittedAtDesc(UUID userId);
    Page<IdentityVerification> findByStatus(VerificationStatus status, Pageable pageable);
}
