package com.lechon.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Request bodies. Note there is deliberately NO price, delivery fee or ID-approval field on customer requests. */
public final class Dtos {
    private Dtos() {}

    public record DeliveryIn(
        @NotNull @Schema(example = "2026-12-24") LocalDate date,
        @NotNull @Schema(example = "10:30:00") LocalTime time,
        @NotBlank @Schema(example = "Maria Santos") String recipientName,
        @NotBlank @Schema(example = "09171234567") String recipientPhone,
        @NotBlank @Schema(example = "12 Mango St, Brgy. Lahug, Cebu City") String address,
        @Schema(example = "Beside the blue chapel") String landmark,
        @Schema(example = "Call on arrival") String instructions) {}

    public record ItemIn(@NotNull UUID productId, @Min(1) @Schema(example = "1") int quantity) {}

    public record CreateOrder(
        @Min(1) @Schema(example = "40") Integer guestCount,
        String notes,
        @NotEmpty @Valid List<ItemIn> items,
        @NotNull @Valid DeliveryIn delivery) {}

    public record ItemPrice(@NotNull UUID orderItemId, @NotNull @DecimalMin("0.00") @Schema(example = "7500.00") BigDecimal unitPrice) {}

    public record QuoteIn(@NotEmpty @Valid List<ItemPrice> items,
                          @NotNull @Schema(example = "2026-12-01T12:00:00Z") OffsetDateTime expiresAt) {}

    public record DeliveryPatch(
        @DecimalMin("0.00") BigDecimal deliveryFee, String driverName,
        @Schema(description = "out_for_delivery or delivered", example = "out_for_delivery") String status,
        String recipientName, String recipientPhone, String address, String landmark, String instructions,
        LocalDate deliveryDate, LocalTime deliveryTime) {}

    public record PaymentIn(@NotBlank @Schema(description = "simulated_card | cash | bank_transfer", example = "simulated_card") String method) {}

    public record SimulateIn(@NotBlank @Schema(description = "success | fail", example = "success") String outcome) {}

    public record ReviewIn(boolean approved, @Schema(example = "Image is unreadable") String reason) {}

    public record ComponentIn(@NotNull UUID componentId, @Min(1) int quantity) {}

    public record ProductIn(@NotBlank String name, String description, Integer sortOrder, @Valid List<ComponentIn> components) {}

    public record ActiveIn(boolean active) {}

    public record AccountIn(@Email @NotBlank String email, @Size(min = 8) String password,
                            @NotBlank String firstName, @NotBlank String lastName, String phone,
                            @NotBlank @Schema(description = "customer | staff | admin", example = "staff") String role) {}

    public record RoleIn(@NotBlank String role) {}
}
