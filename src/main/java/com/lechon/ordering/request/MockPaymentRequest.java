package com.lechon.ordering.request;

import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record MockPaymentRequest(
        @NotNull UUID orderId,
        @Schema(description = "Simulated result to record. Defaults to SUCCESS. No real payment is made.") Outcome outcome) {
    public enum Outcome { SUCCESS, FAILURE }
}
