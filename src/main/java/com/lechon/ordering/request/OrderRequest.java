package com.lechon.ordering.request;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import com.lechon.ordering.entity.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record OrderRequest(
        @Schema(description = "Saved address id. Provide exactly one of addressId or newAddress.") UUID addressId,
        @Valid @Schema(description = "New address to save and use. Provide exactly one of addressId or newAddress.") AddressRequest newAddress,
        @NotNull @Schema(description = "Delivery date, Asia/Manila local date", example = "2030-01-15") LocalDate deliveryDate,
        @NotNull @Schema(description = "Delivery time, Asia/Manila local time", example = "12:00") LocalTime deliveryTime,
        @NotNull PaymentMethod paymentMethod,
        @NotEmpty List<@Valid @NotNull OrderItemRequest> items) {}
