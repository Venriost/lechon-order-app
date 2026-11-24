package com.lechon.service;

import static com.lechon.domain.OrderStatus.*;

import com.lechon.common.ApiException;
import com.lechon.domain.OrderLifecycle;
import com.lechon.domain.OrderLifecycle.Actor;
import com.lechon.repo.OrderRepo;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * YES-20/32: SIMULATED payments only. No provider is called and no money moves.
 * Keep this class as the single seam to replace with a real gateway (e.g. PayMongo) later.
 */
@Service
public class PaymentService {
    private static final Set<String> METHODS = Set.of("simulated_card", "cash", "bank_transfer");
    private final JdbcTemplate jdbc;
    private final OrderRepo orders;
    private final ActivityLogService logs;

    public PaymentService(JdbcTemplate jdbc, OrderRepo orders, ActivityLogService logs) {
        this.jdbc = jdbc; this.orders = orders; this.logs = logs;
    }

    /** Creates a PENDING payment (also used to retry after a simulated failure). */
    @Transactional
    public Map<String, Object> start(UUID userId, UUID orderId, String method) {
        if (!METHODS.contains(method)) throw ApiException.badRequest("Unknown payment method");
        var order = orders.lock(orderId);
        if (!userId.equals(order.get("customer_id"))) throw ApiException.notFound("Order not found");
        if (orders.statusOf(order) != ACCEPTED) throw ApiException.conflict("Payment is only available after you accept the quote");
        BigDecimal quote = jdbc.queryForObject("select total_price from quotes where order_id = ? and status = 'accepted'", BigDecimal.class, orderId);
        BigDecimal fee = jdbc.queryForObject("select coalesce(delivery_fee, 0) from deliveries where order_id = ?", BigDecimal.class, orderId);
        jdbc.update("update payments set status = 'failed', failure_reason = 'Replaced by a new attempt' where order_id = ? and status = 'pending'", orderId);
        UUID id = jdbc.queryForObject("insert into payments(order_id, amount, method) values (?,?,?) returning id",
                UUID.class, orderId, quote.add(fee), method);
        logs.log(userId, "payment_started_simulated", "payments", id, Map.of("method", method));
        return Map.of("id", id, "status", "pending", "amount", quote.add(fee), "method", method, "simulated", true);
    }

    /** Customer runs the simulated card checkout: outcome "success" or "fail". */
    @Transactional
    public Map<String, Object> simulate(UUID userId, UUID paymentId, String outcome) {
        UUID orderId = orderOf(paymentId);
        var order = orders.lock(orderId);
        if (!userId.equals(order.get("customer_id"))) throw ApiException.notFound("Payment not found");
        var p = lockPayment(paymentId);
        if (!"pending".equals(p.get("status"))) throw ApiException.conflict("This payment is no longer pending");
        if (!"simulated_card".equals(p.get("method"))) throw ApiException.forbidden("Cash and bank transfers are confirmed by staff");
        if ("fail".equals(outcome)) {
            jdbc.update("update payments set status = 'failed', failure_reason = 'Simulated card declined' where id = ?", paymentId);
            logs.log(userId, "payment_failed_simulated", "payments", paymentId, Map.of());
            return Map.of("id", paymentId, "status", "failed", "retry", true);
        }
        if (!"success".equals(outcome)) throw ApiException.badRequest("outcome must be success or fail");
        return settle(orderId, paymentId, userId, Actor.CUSTOMER);
    }

    /** Staff confirm a cash / bank-transfer payment inside the demo flow. */
    @Transactional
    public Map<String, Object> markPaid(UUID staffId, UUID paymentId) {
        UUID orderId = orderOf(paymentId);
        orders.lock(orderId);
        var p = lockPayment(paymentId);
        if (!"pending".equals(p.get("status"))) throw ApiException.conflict("This payment is no longer pending");
        if ("simulated_card".equals(p.get("method"))) throw ApiException.conflict("Simulated card payments are completed by the customer checkout");
        return settle(orderId, paymentId, staffId, Actor.STAFF);
    }

    private Map<String, Object> settle(UUID orderId, UUID paymentId, UUID actor, Actor role) {
        var order = orders.lock(orderId);
        OrderLifecycle.require(orders.statusOf(order), PAID, role);
        jdbc.update("update payments set status = 'paid', paid_at = now() where id = ?", paymentId);
        orders.setStatus(orderId, PAID);
        logs.log(actor, "payment_paid_simulated", "payments", paymentId, Map.of("order_id", orderId));
        return Map.of("id", paymentId, "status", "paid", "order_status", "paid");
    }

    private UUID orderOf(UUID paymentId) {
        return jdbc.query("select order_id from payments where id = ?", (rs, i) -> rs.getObject(1, UUID.class), paymentId)
                .stream().findFirst().orElseThrow(() -> ApiException.notFound("Payment not found"));
    }

    private Map<String, Object> lockPayment(UUID id) {
        return jdbc.queryForList("select * from payments where id = ? for update", id).stream().findFirst()
                .orElseThrow(() -> ApiException.notFound("Payment not found"));
    }
}
