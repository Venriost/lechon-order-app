package com.lechon.ordering.response;

import java.math.BigDecimal;
import java.util.UUID;

public record VariantResponse(UUID id, String name, BigDecimal price, boolean active) {}
