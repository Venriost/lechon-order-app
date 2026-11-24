package com.lechon.domain;

public enum OrderStatus {
    PENDING_REVIEW, QUOTED, ACCEPTED, DECLINED, EXPIRED, PAID, OUT_FOR_DELIVERY, DELIVERED, COMPLETED;

    public String db() { return name().toLowerCase(); }

    public static OrderStatus from(String db) { return valueOf(db.toUpperCase()); }
}
