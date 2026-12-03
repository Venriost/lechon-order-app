package com.lechon.ordering.util;

import java.util.List;
import com.lechon.ordering.entity.*;
import com.lechon.ordering.response.*;

/** Entity to DTO mapping. Call inside a service transaction so lazy associations can load. */
public final class Mappers {
    private Mappers() {}

    public static UserResponse user(User u) {
        return new UserResponse(u.getId(), u.getFirstName(), u.getLastName(), u.getEmail(),
                u.getAuthorities().stream().map(a -> a.getAuthority()).toList());
    }

    public static CategoryResponse category(ProductCategory c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getDescription(), c.isActive(),
                c.getMaxUnitsPerOrder(), c.getMaxUnitsPerCustomerPerDay(), c.getCreatedAt(), c.getUpdatedAt());
    }

    public static VariantResponse variant(ProductVariant v) {
        return new VariantResponse(v.getId(), v.getName(), v.getPrice(), v.isActive());
    }

    public static ProductResponse product(Product p, List<VariantResponse> variants) {
        return new ProductResponse(p.getId(), p.getCategory().getId(), p.getCategory().getName(), p.getName(),
                p.getDescription(), p.getPrice(), p.getImageReference(), p.isActive(), p.getCreatedAt(),
                p.getUpdatedAt(), variants);
    }

    public static AddressResponse address(Address a) {
        return new AddressResponse(a.getId(), a.getLabel(), a.getFullAddress(), a.getLatitude(), a.getLongitude(),
                a.getDeliveryInstructions(), a.getCreatedAt(), a.getUpdatedAt());
    }

    /** @param reveal true only for admin detail views; everywhere else the ID number is masked. */
    public static VerificationResponse verification(IdentityVerification v, boolean reveal) {
        return new VerificationResponse(v.getId(), v.getUser().getId(), v.getIdType(),
                reveal ? v.getIdNumber() : mask(v.getIdNumber()), v.getStatus(), v.getSubmittedAt(),
                v.getReviewedAt(), v.getReviewedBy() == null ? null : v.getReviewedBy().getId(),
                v.getRejectionReason());
    }

    static String mask(String value) {
        if (value == null || value.length() <= 4) return "****";
        return "*".repeat(value.length() - 4) + value.substring(value.length() - 4);
    }

    public static PaymentResponse payment(Payment p) {
        String note = p.getMethod() == PaymentMethod.MOCK_ONLINE_PAYMENT
                ? "Simulated payment only. No real transaction took place." : null;
        return new PaymentResponse(p.getId(), p.getReference(), p.getOrder().getId(), p.getMethod(), p.getAmount(),
                p.getStatus(), p.getCreatedAt(), p.getUpdatedAt(), note);
    }

    public static OrderResponse order(Order o) {
        Payment p = o.getPayment();
        return new OrderResponse(o.getId(), o.getUser().getId(),
                o.getUser().getFirstName() + " " + o.getUser().getLastName(), o.getUser().getEmail(), o.getStatus(),
                o.getDeliveryDate(), o.getDeliveryTime(),
                new OrderResponse.DeliveryInfo(o.getSourceAddressId(), o.getDeliveryLabel(), o.getDeliveryAddress(),
                        o.getDeliveryLatitude(), o.getDeliveryLongitude(), o.getDeliveryInstructions()),
                o.getSubtotal(), o.getDeliveryFee(), o.getTotal(),
                p == null ? null : p.getMethod(), p == null ? null : p.getStatus(),
                o.getItems().stream().map(i -> new OrderResponse.Item(i.getId(), i.getProduct().getId(),
                        i.getVariant() == null ? null : i.getVariant().getId(), i.getProductName(),
                        i.getVariantName(), i.getQuantity(), i.getUnitPrice(), i.getLineSubtotal())).toList(),
                o.getStatusHistory().stream().map(h -> new OrderResponse.StatusChange(h.getFromStatus(),
                        h.getToStatus(), h.getChangedBy().getId(), h.getChangedAt())).toList(),
                o.getCreatedAt(), o.getUpdatedAt());
    }
}
