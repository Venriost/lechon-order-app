package com.lechon.ordering.controller;

import java.util.UUID;
import com.lechon.ordering.response.PaymentResponse;
import com.lechon.ordering.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/payments")
@Tag(name = "13. Payments (admin)")
public class AdminPaymentController {
    private final PaymentService service;

    public AdminPaymentController(PaymentService service) { this.service = service; }

    @PatchMapping("/{orderId}/mark-paid")
    @Operation(summary = "Mark a cash-on-delivery payment as paid", description = "Only UNPAID cash-on-delivery payments of non-cancelled orders.")
    public PaymentResponse markPaid(@PathVariable UUID orderId) { return service.markCodPaid(orderId); }
}
