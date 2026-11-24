package ph.lechon.backend.order;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import ph.lechon.backend.common.BadRequestException;
import ph.lechon.backend.db.RlsJdbc;

/**
 * Customer order creation (YES-13). The order, its items and its delivery details are saved
 * in ONE transaction, as the customer, so the database rules apply:
 * 2 days minimum notice, 5 AM to 9 PM window, only active products, no price from the customer.
 *
 * The checks here only exist to give friendly messages early. The database is the final judge.
 */
@Service
public class OrderService {

    private static final ZoneId MANILA = ZoneId.of("Asia/Manila");
    private static final LocalTime FIRST_SLOT = LocalTime.of(5, 0);
    private static final LocalTime LAST_SLOT = LocalTime.of(21, 0);
    private static final Pattern PHONE = Pattern.compile("^[0-9+() -]{7,30}$");
    private static final BigDecimal MAX_WEIGHT = new BigDecimal("999.99");
    private static final int MAX_LINES = 20;

    private final RlsJdbc db;
    private final boolean requireApprovedId;

    public OrderService(RlsJdbc db,
                        @Value("${lechon.orders.require-approved-id:false}") boolean requireApprovedId) {
        this.db = db;
        this.requireApprovedId = requireApprovedId;
    }

    public OrderSummary createOrder(UUID customerId, CreateOrderRequest req) {
        validate(req);

        // Customers cannot read their own ID records (by design), so this check is done by the backend.
        if (requireApprovedId && !db.asBackend(c -> hasApprovedId(c, customerId))) {
            throw new BadRequestException("Your valid ID must be approved before you can place an order");
        }

        return db.asUser(customerId, c -> {
            ensureProductsAvailable(c, req.items());

            UUID orderId;
            String status;
            OffsetDateTime createdAt;
            try (PreparedStatement ps = c.prepareStatement(
                    "insert into public.orders(user_id, notes) values (?, ?) returning id, status::text, created_at")) {
                ps.setObject(1, customerId);
                ps.setString(2, blankToNull(req.notes()));
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    orderId = (UUID) rs.getObject(1);
                    status = rs.getString(2);
                    createdAt = rs.getObject(3, OffsetDateTime.class);
                }
            }

            try (PreparedStatement ps = c.prepareStatement(
                    "insert into public.order_items(order_id, product_id, quantity, requested_weight_kg) values (?,?,?,?)")) {
                for (CreateOrderRequest.Item item : req.items()) {
                    ps.setObject(1, orderId);
                    ps.setObject(2, item.productId());
                    ps.setInt(3, item.quantity());
                    ps.setBigDecimal(4, item.requestedWeightKg());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            CreateOrderRequest.Delivery d = req.delivery();
            try (PreparedStatement ps = c.prepareStatement(
                    "insert into public.deliveries(order_id, delivery_date, delivery_time, recipient_name, recipient_phone, "
                  + "street, barangay, city, province, postal_code, landmark, delivery_instructions) "
                  + "values (?,?,?,?,?,?,?,?,?,?,?,?)")) {
                ps.setObject(1, orderId);
                ps.setObject(2, d.date());
                ps.setObject(3, d.time());
                ps.setString(4, d.recipientName().trim());
                ps.setString(5, d.recipientPhone().trim());
                ps.setString(6, d.street().trim());
                ps.setString(7, d.barangay().trim());
                ps.setString(8, d.city().trim());
                ps.setString(9, d.province().trim());
                ps.setString(10, blankToNull(d.postalCode()));
                ps.setString(11, blankToNull(d.landmark()));
                ps.setString(12, blankToNull(d.instructions()));
                ps.executeUpdate();
            }
            return new OrderSummary(orderId, status, createdAt);
        });
    }

    /** The customer's own order (the database hides everyone else's). */
    public Optional<OrderView> getOrder(UUID userId, UUID orderId) {
        return db.asUser(userId, c -> {
            String status;
            String notes;
            OffsetDateTime createdAt;
            try (PreparedStatement ps = c.prepareStatement(
                    "select status::text, notes, created_at from public.orders where id = ?")) {
                ps.setObject(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return Optional.<OrderView>empty();
                    status = rs.getString(1);
                    notes = rs.getString(2);
                    createdAt = rs.getObject(3, OffsetDateTime.class);
                }
            }

            List<OrderView.ItemView> items = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "select i.product_id, p.name, i.quantity, i.requested_weight_kg, i.quoted_unit_price, i.quoted_total "
                  + "from public.order_items i left join public.products p on p.id = i.product_id "
                  + "where i.order_id = ? order by p.name")) {
                ps.setObject(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(new OrderView.ItemView((UUID) rs.getObject(1), rs.getString(2), rs.getInt(3),
                                rs.getBigDecimal(4), rs.getBigDecimal(5), rs.getBigDecimal(6)));
                    }
                }
            }

            OrderView.DeliveryView delivery = null;
            try (PreparedStatement ps = c.prepareStatement(
                    "select delivery_date, delivery_time, recipient_name, recipient_phone, street, barangay, city, province, "
                  + "postal_code, landmark, delivery_instructions, delivery_fee, delivered_at "
                  + "from public.deliveries where order_id = ?")) {
                ps.setObject(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        delivery = new OrderView.DeliveryView(
                                rs.getObject(1, LocalDate.class), rs.getObject(2, LocalTime.class),
                                rs.getString(3), rs.getString(4), rs.getString(5), rs.getString(6), rs.getString(7),
                                rs.getString(8), rs.getString(9), rs.getString(10), rs.getString(11),
                                rs.getBigDecimal(12), rs.getObject(13, OffsetDateTime.class));
                    }
                }
            }
            return Optional.of(new OrderView(orderId, status, notes, createdAt, items, delivery));
        });
    }

    // ------------------------------------------------------------------ checks

    private void validate(CreateOrderRequest req) {
        if (req == null) throw new BadRequestException("Request body is missing");
        List<CreateOrderRequest.Item> items = req.items();
        if (items == null || items.isEmpty()) throw new BadRequestException("Add at least one item to the order");
        if (items.size() > MAX_LINES) throw new BadRequestException("An order can have at most " + MAX_LINES + " different items");

        Set<UUID> seen = new HashSet<>();
        for (CreateOrderRequest.Item item : items) {
            if (item == null || item.productId() == null) throw new BadRequestException("Every item needs a product");
            if (!seen.add(item.productId())) {
                throw new BadRequestException("Each product can appear only once; change its quantity instead");
            }
            if (item.quantity() < 1 || item.quantity() > 100) {
                throw new BadRequestException("Quantity must be between 1 and 100");
            }
            BigDecimal w = item.requestedWeightKg();
            if (w != null && (w.signum() <= 0 || w.compareTo(MAX_WEIGHT) > 0)) {
                throw new BadRequestException("Requested weight must be between 0.1 and 999.99 kg");
            }
        }

        CreateOrderRequest.Delivery d = req.delivery();
        if (d == null) throw new BadRequestException("Delivery details are required");
        if (d.date() == null || d.time() == null) throw new BadRequestException("Choose a delivery date and time");
        LocalDate earliest = LocalDate.now(MANILA).plusDays(2);
        if (d.date().isBefore(earliest)) {
            throw new BadRequestException("Delivery must be scheduled at least 2 days in advance");
        }
        if (d.time().isBefore(FIRST_SLOT) || d.time().isAfter(LAST_SLOT)) {
            throw new BadRequestException("Delivery time must be between 5:00 AM and 9:00 PM");
        }
        requireText(d.recipientName(), "Recipient name");
        requireText(d.street(), "Street");
        requireText(d.barangay(), "Barangay");
        requireText(d.city(), "City");
        requireText(d.province(), "Province");
        requireText(d.recipientPhone(), "Recipient phone");
        if (!PHONE.matcher(d.recipientPhone().trim()).matches()) {
            throw new BadRequestException("Recipient phone number looks invalid");
        }
    }

    private static void requireText(String value, String label) {
        if (value == null || value.isBlank()) throw new BadRequestException(label + " is required");
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    /** Customers can only see ACTIVE products, so an inactive or unknown product simply is not found. */
    private void ensureProductsAvailable(java.sql.Connection c, List<CreateOrderRequest.Item> items) throws java.sql.SQLException {
        UUID[] ids = items.stream().map(CreateOrderRequest.Item::productId).toArray(UUID[]::new);
        Array array = c.createArrayOf("uuid", ids);
        try (PreparedStatement ps = c.prepareStatement("select count(*) from public.products where id = any(?)")) {
            ps.setArray(1, array);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getLong(1) != ids.length) {
                    throw new BadRequestException("One or more products are not available");
                }
            }
        }
    }

    private boolean hasApprovedId(java.sql.Connection c, UUID customerId) throws java.sql.SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "select exists (select 1 from public.user_ids where user_id = ? and status = 'approved')")) {
            ps.setObject(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBoolean(1);
            }
        }
    }
}
