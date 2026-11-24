package com.lechon.service;

import com.lechon.common.ApiException;
import com.lechon.config.AppProps;
import com.lechon.domain.DeliveryRules;
import com.lechon.domain.OrderLifecycle.Actor;
import com.lechon.domain.OrderLifecycle;
import com.lechon.domain.OrderStatus;
import com.lechon.repo.OrderRepo;
import com.lechon.web.Dtos.CreateOrder;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final JdbcTemplate jdbc;
    private final OrderRepo orders;
    private final ActivityLogService logs;
    private final ZoneId zone;

    public OrderService(JdbcTemplate jdbc, OrderRepo orders, ActivityLogService logs, AppProps props) {
        this.jdbc = jdbc; this.orders = orders; this.logs = logs; this.zone = ZoneId.of(props.timezone());
    }

    /** YES-13: order + items + delivery are written in ONE transaction; any failure rolls back everything. */
    @Transactional
    public Map<String, Object> create(UUID customerId, CreateOrder r) {
        DeliveryRules.validate(r.delivery().date(), r.delivery().time(), LocalDate.now(zone));
        UUID orderId = jdbc.queryForObject(
            "insert into orders(customer_id, guest_count, notes) values (?,?,?) returning id", UUID.class,
            customerId, r.guestCount(), r.notes());
        for (var item : r.items()) {
            Integer ok = jdbc.queryForObject("select count(*) from products where id = ? and is_active", Integer.class, item.productId());
            if (ok == null || ok == 0) throw ApiException.unprocessable("Product is not available: " + item.productId());
            jdbc.update("insert into order_items(order_id, product_id, quantity) values (?,?,?)", orderId, item.productId(), item.quantity());
        }
        var d = r.delivery();
        jdbc.update("""
            insert into deliveries(order_id, delivery_date, delivery_time, recipient_name, recipient_phone, address, landmark, instructions)
            values (?,?,?,?,?,?,?,?)""", orderId, d.date(), d.time(), d.recipientName(), d.recipientPhone(), d.address(), d.landmark(), d.instructions());
        logs.log(customerId, "order_created", "orders", orderId, Map.of("items", r.items().size()));
        return Map.of("id", orderId, "status", OrderStatus.PENDING_REVIEW.db());
    }

    public List<Map<String, Object>> listMine(UUID customerId) {
        orders.expireStale();
        return jdbc.queryForList(LIST_SQL + " where o.customer_id = ? order by o.created_at desc", customerId);
    }

    public List<Map<String, Object>> listAll(String status) {
        orders.expireStale();
        if (status == null || status.isBlank()) return jdbc.queryForList(LIST_SQL + " order by o.created_at desc");
        return jdbc.queryForList(LIST_SQL + " where o.status = ? order by o.created_at desc", status);
    }

    private static final String LIST_SQL = """
        select o.id, o.status, o.created_at, o.guest_count, d.delivery_date, d.delivery_time,
               pr.first_name || ' ' || pr.last_name as customer_name,
               (select q.total_price from quotes q where q.order_id = o.id and q.status in ('active','accepted') order by q.created_at desc limit 1) as quote_total,
               (select p.status from payments p where p.order_id = o.id order by p.created_at desc limit 1) as payment_status
        from orders o join deliveries d on d.order_id = o.id join profiles pr on pr.id = o.customer_id""";

    /** Customers only ever see their own order (a foreign id looks like "not found"). */
    public Map<String, Object> get(UUID orderId, UUID userId, boolean staff) {
        orders.expireStale();
        var rows = jdbc.queryForList("""
            select o.*, pr.first_name || ' ' || pr.last_name as customer_name, pr.phone as customer_phone
            from orders o join profiles pr on pr.id = o.customer_id where o.id = ?""", orderId);
        if (rows.isEmpty()) throw ApiException.notFound("Order not found");
        var order = rows.get(0);
        if (!staff && !userId.equals(order.get("customer_id"))) throw ApiException.notFound("Order not found");
        var out = new LinkedHashMap<String, Object>();
        out.put("order", order);
        out.put("items", jdbc.queryForList("""
            select oi.id, oi.product_id, p.name as product_name, oi.quantity, oi.unit_price_snapshot
            from order_items oi join products p on p.id = oi.product_id where oi.order_id = ?""", orderId));
        out.put("delivery", jdbc.queryForList("select * from deliveries where order_id = ?", orderId).stream().findFirst().orElse(null));
        out.put("quote", jdbc.queryForList("select * from quotes where order_id = ? order by created_at desc limit 1", orderId).stream().findFirst().orElse(null));
        out.put("payments", jdbc.queryForList("select * from payments where order_id = ? order by created_at desc", orderId));
        return out;
    }

    /** YES-29: customer confirms receipt after delivery. This never allows editing order details. */
    @Transactional
    public Map<String, Object> confirmReceipt(UUID userId, UUID orderId) {
        var order = orders.lock(orderId);
        if (!userId.equals(order.get("customer_id"))) throw ApiException.notFound("Order not found");
        OrderLifecycle.require(orders.statusOf(order), OrderStatus.COMPLETED, Actor.CUSTOMER);
        jdbc.update("update orders set status = 'completed', received_confirmed_at = now() where id = ?", orderId);
        logs.log(userId, "receipt_confirmed", "orders", orderId, Map.of());
        return Map.of("id", orderId, "status", "completed");
    }

    /** YES-31: SIMULATED route. Static sample waypoints; no device location, no live rider tracking. */
    public Map<String, Object> tracking(UUID orderId, UUID userId, boolean staff) {
        var o = get(orderId, userId, staff);
        @SuppressWarnings("unchecked") var delivery = (Map<String, Object>) o.get("delivery");
        var waypoints = new ArrayList<Map<String, Object>>();
        waypoints.add(Map.of("name", "Lechon kitchen (sample)", "x", 8, "y", 78));
        waypoints.add(Map.of("name", "Main road (sample)", "x", 30, "y", 50));
        waypoints.add(Map.of("name", "Highway junction (sample)", "x", 58, "y", 62));
        waypoints.add(Map.of("name", "Neighborhood (sample)", "x", 80, "y", 30));
        waypoints.add(Map.of("name", "Delivery address (sample)", "x", 92, "y", 18));
        var out = new LinkedHashMap<String, Object>();
        out.put("simulated", true);
        out.put("label", "SIMULATED tracking. Not a real rider or device location.");
        out.put("progress", delivery == null ? 0 : delivery.get("sim_progress"));
        out.put("waypoints", waypoints);
        out.put("status", ((Map<?, ?>) o.get("order")).get("status"));
        return out;
    }
}
