package ph.lechon.backend.order;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Answer to "order placed". */
public record OrderSummary(UUID id, String status, OffsetDateTime createdAt) {
}
