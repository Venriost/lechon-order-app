package com.lechon.ordering.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import com.lechon.ordering.entity.OrderStatus;
import com.lechon.ordering.entity.PaymentMethod;
import com.lechon.ordering.entity.PaymentStatus;

public record OrderResponse(UUID id, UUID customerId, String customerName, String customerEmail, OrderStatus status,
                            LocalDate deliveryDate, LocalTime deliveryTime, DeliveryInfo delivery,
                            BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal total,
                            PaymentMethod paymentMethod, PaymentStatus paymentStatus,
                            List<Item> items, List<StatusChange> statusHistory, Instant createdAt, Instant updatedAt) {

    /** Delivery details as they were when the order was placed. */
    public record DeliveryInfo(UUID sourceAddressId, String label, String address, BigDecimal latitude,
                               BigDecimal longitude, String instructions) {}

    public record Item(UUID id, UUID productId, UUID variantId, String productName, String variantName,
                       int quantity, BigDecimal unitPrice, BigDecimal lineSubtotal) {}

    public record StatusChange(OrderStatus fromStatus, OrderStatus toStatus, UUID changedBy, Instant changedAt) {}
}
