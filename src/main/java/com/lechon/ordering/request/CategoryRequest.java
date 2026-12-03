package com.lechon.ordering.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 500) String description,
        @Min(1) Integer maxUnitsPerOrder,
        @Min(1) Integer maxUnitsPerCustomerPerDay,
        Boolean active) {}
