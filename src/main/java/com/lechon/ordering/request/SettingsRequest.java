package com.lechon.ordering.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SettingsRequest(
        @NotNull @Min(1) @Max(value = 24, message = "must be at most 24") Integer maxAdvanceMonths) {}
