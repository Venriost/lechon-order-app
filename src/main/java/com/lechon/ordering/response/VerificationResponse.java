package com.lechon.ordering.response;

import java.time.Instant;
import java.util.UUID;
import com.lechon.ordering.entity.VerificationStatus;

public record VerificationResponse(UUID id, UUID customerId, String idType, String idNumber, VerificationStatus status,
                                   Instant submittedAt, Instant reviewedAt, UUID reviewedBy, String rejectionReason) {}
