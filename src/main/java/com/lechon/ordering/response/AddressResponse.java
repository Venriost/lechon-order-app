package com.lechon.ordering.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AddressResponse(UUID id, String label, String fullAddress, BigDecimal latitude, BigDecimal longitude,
                              String deliveryInstructions, Instant createdAt, Instant updatedAt) {}
