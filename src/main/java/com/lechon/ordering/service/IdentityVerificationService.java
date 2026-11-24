package com.lechon.ordering.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.lechon.ordering.entity.IdentityVerification;
import com.lechon.ordering.entity.User;
import com.lechon.ordering.entity.VerificationStatus;
import com.lechon.ordering.repository.IdentityVerificationRepository;
import com.lechon.ordering.repository.UserRepository;
import com.lechon.ordering.request.IdentityVerificationRequest;
import com.lechon.ordering.response.MyVerificationResponse;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.response.VerificationResponse;
import com.lechon.ordering.util.Errors;
import com.lechon.ordering.util.FindAuthenticatedUser;
import com.lechon.ordering.util.Mappers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Simulated, admin-reviewed ID verification. Nothing is checked against a real government source. */
@Service
public class IdentityVerificationService {
    private final IdentityVerificationRepository verifications;
    private final UserRepository users;
    private final FindAuthenticatedUser currentUser;
    private final Clock clock;

    public IdentityVerificationService(IdentityVerificationRepository verifications, UserRepository users,
                                       FindAuthenticatedUser currentUser, Clock clock) {
        this.verifications = verifications; this.users = users; this.currentUser = currentUser; this.clock = clock;
    }

    /** New submission. Blocked while the latest one is PENDING or APPROVED; allowed after a rejection. */
    @Transactional
    public VerificationResponse submit(IdentityVerificationRequest request) {
        UUID userId = currentUser.getAuthenticatedUser().getId();
        verifications.findFirstByUserIdOrderBySubmittedAtDesc(userId).ifPresent(latest -> {
            if (latest.getStatus() == VerificationStatus.PENDING)
                throw Errors.conflict("You already have a verification waiting for review");
            if (latest.getStatus() == VerificationStatus.APPROVED)
                throw Errors.conflict("Your ID is already verified");
        });
        IdentityVerification v = new IdentityVerification();
        v.setUser(users.getReferenceById(userId));
        v.setIdType(request.idType().trim());
        v.setIdNumber(request.idNumber().trim());
        v.setStatus(VerificationStatus.PENDING);
        v.setSubmittedAt(Instant.now(clock));
        return Mappers.verification(verifications.save(v), false);
    }

    @Transactional(readOnly = true)
    public MyVerificationResponse mine() {
        List<IdentityVerification> all = verifications.findByUserIdOrderBySubmittedAtDesc(currentUser.getAuthenticatedUser().getId());
        if (all.isEmpty()) throw Errors.notFound("No ID verification has been submitted");
        List<VerificationResponse> history = all.stream().map(v -> Mappers.verification(v, false)).toList();
        return new MyVerificationResponse(history.get(0), history);
    }

    @Transactional(readOnly = true)
    public PageResponse<VerificationResponse> adminList(VerificationStatus status, Pageable pageable) {
        Page<IdentityVerification> page = status == null ? verifications.findAll(pageable)
                : verifications.findByStatus(status, pageable);
        return PageResponse.of(page, v -> Mappers.verification(v, false));
    }

    @Transactional(readOnly = true)
    public VerificationResponse adminGet(UUID id) { return Mappers.verification(find(id), true); }

    @Transactional
    public VerificationResponse approve(UUID id) { return review(id, VerificationStatus.APPROVED, null); }

    @Transactional
    public VerificationResponse reject(UUID id, String reason) {
        return review(id, VerificationStatus.REJECTED, reason == null || reason.isBlank() ? null : reason.trim());
    }

    private VerificationResponse review(UUID id, VerificationStatus outcome, String reason) {
        IdentityVerification v = find(id);
        if (v.getStatus() != VerificationStatus.PENDING)
            throw Errors.conflict("Only PENDING verifications can be reviewed (current status: " + v.getStatus() + ")");
        User admin = users.getReferenceById(currentUser.getAuthenticatedUser().getId());
        v.setStatus(outcome);
        v.setReviewedAt(Instant.now(clock));
        v.setReviewedBy(admin);
        v.setRejectionReason(reason);
        return Mappers.verification(verifications.save(v), true);
    }

    private IdentityVerification find(UUID id) {
        return verifications.findById(id).orElseThrow(() -> Errors.notFound("Verification not found"));
    }
}
