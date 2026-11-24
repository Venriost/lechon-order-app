package com.lechon.ordering.entity;

import java.time.Instant;
import jakarta.persistence.*;

@Entity
@Table(name = "order_status_history", indexes = @Index(name = "idx_status_history_order", columnList = "order_id"))
public class OrderStatusHistory extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private OrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus toStatus;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "changed_by", nullable = false)
    private User changedBy;

    @Column(nullable = false)
    private Instant changedAt;

    public OrderStatusHistory() {}

    public OrderStatusHistory(OrderStatus fromStatus, OrderStatus toStatus, User changedBy, Instant changedAt) {
        this.fromStatus = fromStatus; this.toStatus = toStatus; this.changedBy = changedBy; this.changedAt = changedAt;
    }

    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    public OrderStatus getFromStatus() { return fromStatus; }
    public OrderStatus getToStatus() { return toStatus; }
    public User getChangedBy() { return changedBy; }
    public Instant getChangedAt() { return changedAt; }
}
