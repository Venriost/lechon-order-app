package ph.lechon.backend.order;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** What a customer sends to place an order: what they want, and when and where to deliver it. */
public record CreateOrderRequest(
        @Size(max = 500) String notes,
        @NotEmpty @Valid List<Item> items,
        @NotNull @Valid Delivery delivery) {

    public record Item(
            @NotNull UUID productId,
            @Min(1) @Max(100) int quantity,
            @DecimalMin("0.1") @DecimalMax("999.99") BigDecimal requestedWeightKg) {
    }

    public record Delivery(
            @NotNull LocalDate date,
            @NotNull LocalTime time,
            @NotBlank @Size(max = 100) String recipientName,
            @NotBlank @Size(max = 30) String recipientPhone,
            @NotBlank @Size(max = 200) String street,
            @NotBlank @Size(max = 100) String barangay,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 100) String province,
            @Size(max = 10) String postalCode,
            @Size(max = 200) String landmark,
            @Size(max = 500) String instructions) {
    }
}
