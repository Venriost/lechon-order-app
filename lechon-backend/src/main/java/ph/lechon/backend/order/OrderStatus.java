package ph.lechon.backend.order;

import java.util.Locale;

/** Mirrors the database enum order_status. A test fails if the two ever drift apart. */
public enum OrderStatus {
    PENDING_REVIEW, QUOTED, ACCEPTED, PAID, PREPARING, READY,
    OUT_FOR_DELIVERY, DELIVERED, COMPLETED, DECLINED, EXPIRED, CANCELLED;

    public String dbValue() {
        return name().toLowerCase(Locale.ROOT);
    }
}
