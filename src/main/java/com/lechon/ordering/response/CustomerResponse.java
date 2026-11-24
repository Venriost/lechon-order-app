package com.lechon.ordering.response;

import java.time.Instant;
import java.util.UUID;
import com.lechon.ordering.entity.VerificationStatus;

/** Basic customer info for admins. Never includes passwords or ID numbers. */
public record CustomerResponse(UUID id, String firstName, String lastName, String email, Instant createdAt,
                               VerificationStatus verificationStatus) {}
