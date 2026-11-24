package com.lechon.service;

import static com.lechon.domain.OrderStatus.*;

import com.lechon.common.ApiException;
import com.lechon.config.AppProps;
import com.lechon.domain.DeliveryRules;
import com.lechon.domain.OrderLifecycle;
import com.lechon.domain.OrderLifecycle.Actor;
import com.lechon.domain.OrderStatus;
import com.lechon.repo.OrderRepo;
import com.lechon.web.Dtos.DeliveryPatch;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryService {
    private final JdbcTemplate jdbc;
    private final OrderRepo orders;
    private final ActivityLogService logs;
    private final ZoneId zone;

    public DeliveryService(JdbcTemplate jdbc, OrderRepo orders, ActivityLogService logs, AppProps props) {
        this.jdbc = jdbc; this.orders = orders; this.logs = logs; this.zone = ZoneId.of(props.timezone());
    }

    /** YES-15: staff set fee/driver/status and may correct delivery details on the customer's behalf. */
    @Transactional
    public Map<String, Object> update(UUID staffId, UUID orderId, DeliveryPatch p) {
        var order = orders.lock(orderId);
        OrderStatus cur = orders.statusOf(order);

        if (p.deliveryDate() != null) DeliveryRules.validateDate(p.deliveryDate(), LocalDate.now(zone));
        if (p.deliveryTime() != null) DeliveryRules.validateTime(p.deliveryTime());

        OrderStatus to = null;
        if (p.status() != null) {
            try { to = OrderStatus.from(p.status()); } catch (IllegalArgumentException e) { throw ApiException.badRequest("Unknown status"); }
            if (to != OUT_FOR_DELIVERY && to != DELIVERED)
                throw ApiException.badRequest("Delivery status must be out_for_delivery or delivered");
            OrderLifecycle.require(cur, to, Actor.STAFF);
        }
        jdbc.update("""
            update deliveries set delivery_fee = coalesce(?, delivery_fee), driver_name = coalesce(?, driver_name),
              recipient_name = coalesce(?, recipient_name), recipient_phone = coalesce(?, recipient_phone),
              address = coalesce(?, address), landmark = coalesce(?, landmark), instructions = coalesce(?, instructions),
              delivery_date = coalesce(?, delivery_date), delivery_time = coalesce(?, delivery_time)
            where order_id = ?""", p.deliveryFee(), p.driverName(), p.recipientName(), p.recipientPhone(), p.address(),
            p.landmark(), p.instructions(), p.deliveryDate(), p.deliveryTime(), orderId);
        if (to != null) {
            orders.setStatus(orderId, to);
            if (to == OUT_FOR_DELIVERY) jdbc.update("update deliveries set sim_progress = 0 where order_id = ?", orderId);
            if (to == DELIVERED) jdbc.update("update deliveries set delivered_at = now(), sim_progress = 100 where order_id = ?", orderId);
        }
        logs.log(staffId, "delivery_updated", "deliveries", orderId, Map.of("status", to == null ? "unchanged" : to.db()));
        return Map.of("id", orderId, "status", (to == null ? cur : to).db());
    }

    /** YES-31: staff nudge the SIMULATED progress marker forward (25% per click). */
    @Transactional
    public Map<String, Object> advanceTracking(UUID staffId, UUID orderId) {
        var order = orders.lock(orderId);
        if (orders.statusOf(order) != OUT_FOR_DELIVERY) throw ApiException.conflict("Simulated tracking only runs while the order is out for delivery");
        Integer progress = jdbc.queryForObject(
            "update deliveries set sim_progress = least(sim_progress + 25, 100) where order_id = ? returning sim_progress", Integer.class, orderId);
        logs.log(staffId, "tracking_advanced_simulated", "deliveries", orderId, Map.of("progress", progress));
        return Map.of("progress", progress, "simulated", true);
    }
}
