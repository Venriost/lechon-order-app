package com.lechon.ordering.response;

import java.time.Instant;
import java.util.UUID;

public record CategoryResponse(UUID id, String name, String description, boolean active, Integer maxUnitsPerOrder,
                               Integer maxUnitsPerCustomerPerDay,
                               Instant createdAt, Instant updatedAt) {}
