package com.lechon.ordering.service;

import java.util.UUID;
import com.lechon.ordering.entity.*;
import com.lechon.ordering.repository.OrderRepository;
import com.lechon.ordering.request.MockPaymentRequest;
import com.lechon.ordering.response.PaymentResponse;
import com.lechon.ordering.util.Errors;
import com.lechon.ordering.util.FindAuthenticatedUser;
import com.lechon.ordering.util.Mappers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Payments are simulated. No gateway is called and no payment credentials are accepted or stored. */
@Service
public class PaymentService {
    private final OrderRepository orders;
    private final FindAuthenticatedUser currentUser;

    public PaymentService(OrderRepository orders, FindAuthenticatedUser currentUser) {
        this.orders = orders; this.currentUser = currentUser;
    }

    /** Records a simulated attempt on the caller's own mock-online order. PAID orders cannot be paid again. */
    @Transactional
    public PaymentResponse mockPay(MockPaymentRequest request) {
        Order order = orders.findByIdAndUserId(request.orderId(), currentUser.getAuthenticatedUser().getId())
                .orElseThrow(() -> Errors.notFound("Order not found"));
        Payment payment = requirePayment(order);
        if (payment.getMethod() != PaymentMethod.MOCK_ONLINE_PAYMENT)
            throw Errors.conflict("This order is not a mock online payment order");
        if (order.getStatus() == OrderStatus.CANCELLED)
            throw Errors.conflict("A cancelled order cannot be paid");
        if (payment.getStatus() == PaymentStatus.PAID)
            throw Errors.conflict("This order is already paid");
        MockPaymentRequest.Outcome outcome = request.outcome() == null ? MockPaymentRequest.Outcome.SUCCESS : request.outcome();
        payment.setStatus(outcome == MockPaymentRequest.Outcome.SUCCESS ? PaymentStatus.PAID : PaymentStatus.FAILED);
        orders.save(order);
        return Mappers.payment(payment);
    }

    /** Owners see their own order's payment; admins see any. Other customers get 404. */
    @Transactional(readOnly = true)
    public PaymentResponse getForOrder(UUID orderId) {
        User caller = currentUser.getAuthenticatedUser();
        Order order = caller.isAdmin() ? orders.findById(orderId).orElse(null)
                : orders.findByIdAndUserId(orderId, caller.getId()).orElse(null);
        if (order == null) throw Errors.notFound("Order not found");
        return Mappers.payment(requirePayment(order));
    }

    /** Admin: record that cash was collected for a cash-on-delivery order. */
    @Transactional
    public PaymentResponse markCodPaid(UUID orderId) {
        Order order = orders.findById(orderId).orElseThrow(() -> Errors.notFound("Order not found"));
        Payment payment = requirePayment(order);
        if (payment.getMethod() != PaymentMethod.CASH_ON_DELIVERY)
            throw Errors.conflict("Only cash-on-delivery payments can be marked paid manually");
        if (order.getStatus() == OrderStatus.CANCELLED)
            throw Errors.conflict("A cancelled order cannot be marked paid");
        if (payment.getStatus() != PaymentStatus.UNPAID)
            throw Errors.conflict("Payment is already " + payment.getStatus());
        payment.setStatus(PaymentStatus.PAID);
        orders.save(order);
        return Mappers.payment(payment);
    }

    private Payment requirePayment(Order order) {
        if (order.getPayment() == null) throw Errors.notFound("Payment not found");
        return order.getPayment();
    }
}
