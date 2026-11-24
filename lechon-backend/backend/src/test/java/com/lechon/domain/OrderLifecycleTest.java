package com.lechon.domain;

import static com.lechon.domain.OrderLifecycle.Actor.*;
import static com.lechon.domain.OrderStatus.*;
import static org.junit.jupiter.api.Assertions.*;

import com.lechon.common.ApiException;
import org.junit.jupiter.api.Test;

class OrderLifecycleTest {
    @Test void happyPathHasTheRightActors() {
        assertTrue(OrderLifecycle.allowed(PENDING_REVIEW, QUOTED, STAFF));
        assertTrue(OrderLifecycle.allowed(QUOTED, ACCEPTED, CUSTOMER));
        assertTrue(OrderLifecycle.allowed(ACCEPTED, PAID, CUSTOMER));
        assertTrue(OrderLifecycle.allowed(ACCEPTED, PAID, STAFF));
        assertTrue(OrderLifecycle.allowed(PAID, OUT_FOR_DELIVERY, STAFF));
        assertTrue(OrderLifecycle.allowed(OUT_FOR_DELIVERY, DELIVERED, STAFF));
        assertTrue(OrderLifecycle.allowed(DELIVERED, COMPLETED, CUSTOMER));
        assertTrue(OrderLifecycle.allowed(QUOTED, EXPIRED, SYSTEM));
    }
    @Test void customersCannotQuoteOrDeliver() {
        assertFalse(OrderLifecycle.allowed(PENDING_REVIEW, QUOTED, CUSTOMER));
        assertFalse(OrderLifecycle.allowed(OUT_FOR_DELIVERY, DELIVERED, CUSTOMER));
        assertFalse(OrderLifecycle.allowed(PAID, OUT_FOR_DELIVERY, CUSTOMER));
    }
    @Test void staffCannotAcceptOrConfirmReceiptForCustomer() {
        assertFalse(OrderLifecycle.allowed(QUOTED, ACCEPTED, STAFF));
        assertFalse(OrderLifecycle.allowed(DELIVERED, COMPLETED, STAFF));
    }
    @Test void cannotSkipOrGoBackwards() {
        assertFalse(OrderLifecycle.allowed(PENDING_REVIEW, PAID, STAFF));
        assertFalse(OrderLifecycle.allowed(ACCEPTED, QUOTED, STAFF));      // price snapshot stays frozen after acceptance
        assertFalse(OrderLifecycle.allowed(DECLINED, ACCEPTED, CUSTOMER));
        assertFalse(OrderLifecycle.allowed(DELIVERED, OUT_FOR_DELIVERY, STAFF));
        assertFalse(OrderLifecycle.allowed(COMPLETED, DELIVERED, STAFF));
    }
    @Test void expiredOrdersCanBeRequoted() {
        assertTrue(OrderLifecycle.allowed(EXPIRED, QUOTED, STAFF));
        assertFalse(OrderLifecycle.allowed(EXPIRED, ACCEPTED, CUSTOMER));
    }
    @Test void requireDistinguishesRoleFromState() {
        assertEquals(403, assertThrows(ApiException.class, () -> OrderLifecycle.require(QUOTED, ACCEPTED, STAFF)).status().value());
        assertEquals(409, assertThrows(ApiException.class, () -> OrderLifecycle.require(PAID, QUOTED, STAFF)).status().value());
    }
}
