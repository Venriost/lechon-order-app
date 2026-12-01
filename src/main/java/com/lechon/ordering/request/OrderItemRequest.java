package com.lechon.ordering.request;

import java.util.UUID;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Prices are never accepted from the client; they are read from the database. */
public record OrderItemRequest(
        @NotNull UUID productId,
        UUID variantId,
        @NotNull @Min(1) @Max(value = 100, message = "must be at most 100 per item") Integer quantity) {}
