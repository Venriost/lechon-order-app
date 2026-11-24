package ph.lechon.backend.order;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Read-only picture of one order for the customer. */
public record OrderView(
        UUID id,
        String status,
        String notes,
        OffsetDateTime createdAt,
        List<ItemView> items,
        DeliveryView delivery) {

    public record ItemView(
            UUID productId,
            String productName,
            int quantity,
            BigDecimal requestedWeightKg,
            BigDecimal quotedUnitPrice,
            BigDecimal quotedTotal) {
    }

    public record DeliveryView(
            LocalDate date,
            LocalTime time,
            String recipientName,
            String recipientPhone,
            String street,
            String barangay,
            String city,
            String province,
            String postalCode,
            String landmark,
            String instructions,
            BigDecimal deliveryFee,
            OffsetDateTime deliveredAt) {
    }
}
