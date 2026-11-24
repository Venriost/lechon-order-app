package com.lechon.service;

import static com.lechon.domain.OrderStatus.*;

import com.lechon.common.ApiException;
import com.lechon.domain.OrderLifecycle;
import com.lechon.domain.OrderLifecycle.Actor;
import com.lechon.domain.OrderStatus;
import com.lechon.repo.OrderRepo;
import com.lechon.web.Dtos.ItemPrice;
import com.lechon.web.Dtos.QuoteIn;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuoteService {
    private final JdbcTemplate jdbc;
    private final OrderRepo orders;
    private final ActivityLogService logs;

    public QuoteService(JdbcTemplate jdbc, OrderRepo orders, ActivityLogService logs) {
        this.jdbc = jdbc; this.orders = orders; this.logs = logs;
    }

    /** YES-14: staff price each item (snapshot saved on the order item), set expiry, order moves to quoted. One transaction. */
    @Transactional
    public Map<String, Object> create(UUID staffId, UUID orderId, QuoteIn in) {
        var order = orders.lock(orderId);
        OrderLifecycle.require(orders.statusOf(order), QUOTED, Actor.STAFF);
        if (!in.expiresAt().isAfter(OffsetDateTime.now())) throw ApiException.unprocessable("Quote expiry must be in the future");

        var items = jdbc.queryForList("select id, quantity from order_items where order_id = ?", orderId);
        var prices = new HashMap<UUID, BigDecimal>();
        for (ItemPrice p : in.items()) prices.put(p.orderItemId(), p.unitPrice());
        if (prices.size() != items.size() || items.stream().anyMatch(i -> !prices.containsKey((UUID) i.get("id"))))
            throw ApiException.unprocessable("Every order item must be priced exactly once");

        BigDecimal total = BigDecimal.ZERO;
        for (var item : items) {
            BigDecimal unit = prices.get((UUID) item.get("id"));
            total = total.add(unit.multiply(BigDecimal.valueOf(((Number) item.get("quantity")).longValue())));
            jdbc.update("update order_items set unit_price_snapshot = ? where id = ?", unit, item.get("id"));
        }
        jdbc.update("update quotes set status = 'superseded' where order_id = ? and status = 'active'", orderId);
        UUID quoteId = jdbc.queryForObject(
            "insert into quotes(order_id, total_price, expires_at, quoted_by) values (?,?,?,?) returning id",
            UUID.class, orderId, total, in.expiresAt(), staffId);
        orders.setStatus(orderId, QUOTED);
        logs.log(staffId, "quote_created", "quotes", quoteId, Map.of("order_id", orderId, "total", total));
        return Map.of("id", quoteId, "total_price", total, "status", "quoted");
    }

    /** YES-14/30: customer accepts or declines an ACTIVE, unexpired quote; quote + order status change atomically. */
    @Transactional
    public Map<String, Object> respond(UUID userId, UUID orderId, boolean accept) {
        orders.expireStale();
        var order = orders.lock(orderId);
        if (!userId.equals(order.get("customer_id"))) throw ApiException.notFound("Order not found");
        OrderStatus cur = orders.statusOf(order);
        if (cur == EXPIRED) throw ApiException.conflict("This quote has expired. Ask staff for a new quote.");
        OrderStatus target = accept ? ACCEPTED : DECLINED;
        OrderLifecycle.require(cur, target, Actor.CUSTOMER);
        int n = jdbc.update("update quotes set status = ?, responded_at = now() where order_id = ? and status = 'active' and expires_at > now()",
                accept ? "accepted" : "declined", orderId);
        if (n == 0) throw ApiException.conflict("There is no active quote to respond to");
        orders.setStatus(orderId, target);
        logs.log(userId, accept ? "quote_accepted" : "quote_declined", "orders", orderId, Map.of());
        return Map.of("id", orderId, "status", target.db());
    }
}
