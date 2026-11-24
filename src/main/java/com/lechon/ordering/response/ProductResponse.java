package com.lechon.ordering.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** {@code variants} is populated on detail endpoints and null in list results. */
public record ProductResponse(UUID id, UUID categoryId, String categoryName, String name, String description,
                              BigDecimal price, String imageReference, boolean active, Instant createdAt,
                              Instant updatedAt, List<VariantResponse> variants) {}
