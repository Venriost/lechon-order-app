package com.lechon.ordering.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Mockup feature: use fictional ID values only. */
public record IdentityVerificationRequest(
        @NotBlank @Size(max = 50) String idType,
        @NotBlank @Size(max = 50) String idNumber) {}
