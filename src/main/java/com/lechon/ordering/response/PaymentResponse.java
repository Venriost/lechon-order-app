package com.lechon.ordering.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.lechon.ordering.entity.PaymentMethod;
import com.lechon.ordering.entity.PaymentStatus;

public record PaymentResponse(UUID id, String reference, UUID orderId, PaymentMethod method, BigDecimal amount,
                              PaymentStatus status, Instant createdAt, Instant updatedAt, String note) {}
