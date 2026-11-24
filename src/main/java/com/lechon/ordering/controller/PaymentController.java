package com.lechon.ordering.controller;

import java.util.UUID;
import com.lechon.ordering.request.MockPaymentRequest;
import com.lechon.ordering.response.PaymentResponse;
import com.lechon.ordering.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@Tag(name = "12. Payments", description = "Simulated only. No payment gateway is called and no payment credentials are stored.")
public class PaymentController {
    private final PaymentService service;

    public PaymentController(PaymentService service) { this.service = service; }

    @PostMapping("/mock")
    @Operation(summary = "Simulate an online payment",
            description = "For your own MOCK_ONLINE_PAYMENT order. outcome SUCCESS (default) records PAID, FAILURE records FAILED (can be retried). Already PAID orders return 409.")
    public PaymentResponse mock(@Valid @RequestBody MockPaymentRequest request) { return service.mockPay(request); }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get the payment of an order", description = "Owner or admin only.")
    public PaymentResponse get(@PathVariable UUID orderId) { return service.getForOrder(orderId); }
}
