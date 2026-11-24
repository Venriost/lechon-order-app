package com.lechon.web;

import com.lechon.common.Auth;
import com.lechon.service.DeliveryService;
import com.lechon.service.IdService;
import com.lechon.service.OrderService;
import com.lechon.service.PaymentService;
import com.lechon.service.QuoteService;
import com.lechon.web.Dtos.DeliveryPatch;
import com.lechon.web.Dtos.QuoteIn;
import com.lechon.web.Dtos.ReviewIn;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasAnyRole('STAFF','ADMIN')")
@Tag(name = "Staff (staff + admin)")
public class StaffController {
    private final OrderService orders;
    private final QuoteService quotes;
    private final DeliveryService delivery;
    private final PaymentService payments;
    private final IdService ids;

    public StaffController(OrderService orders, QuoteService quotes, DeliveryService delivery, PaymentService payments, IdService ids) {
        this.orders = orders; this.quotes = quotes; this.delivery = delivery; this.payments = payments; this.ids = ids;
    }

    @GetMapping("/orders")
    @Operation(summary = "All orders, optional status filter", description = "Roles: staff, admin.")
    public List<Map<String, Object>> list(@RequestParam(required = false) String status) { return orders.listAll(status); }

    @PostMapping("/orders/{id}/quote")
    @Operation(summary = "Quote a pending order", description = "Roles: staff, admin. Saves a price snapshot on each order item and sets the expiry.")
    public Map<String, Object> quote(Authentication a, @PathVariable UUID id, @Valid @RequestBody QuoteIn body) {
        return quotes.create(Auth.id(a), id, body);
    }

    @PatchMapping("/orders/{id}/delivery")
    @Operation(summary = "Set delivery fee, driver, status; correct delivery details", description = "Roles: staff, admin. status: out_for_delivery or delivered.")
    public Map<String, Object> patchDelivery(Authentication a, @PathVariable UUID id, @Valid @RequestBody DeliveryPatch body) {
        return delivery.update(Auth.id(a), id, body);
    }

    @PostMapping("/orders/{id}/tracking/advance")
    @Operation(summary = "Advance the SIMULATED tracking marker by 25%", description = "Roles: staff, admin. Only while out for delivery.")
    public Map<String, Object> advance(Authentication a, @PathVariable UUID id) { return delivery.advanceTracking(Auth.id(a), id); }

    @PostMapping("/payments/{id}/mark-paid")
    @Operation(summary = "Mark a cash / bank-transfer payment paid (demo flow)", description = "Roles: staff, admin. No money moves.")
    public Map<String, Object> markPaid(Authentication a, @PathVariable UUID id) { return payments.markPaid(Auth.id(a), id); }

    @GetMapping("/ids")
    @Operation(summary = "ID review queue (numbers masked)", description = "Roles: staff, admin. status=pending|approved|rejected (optional).")
    public List<Map<String, Object>> idQueue(@RequestParam(required = false) String status) { return ids.queue(status); }

    @GetMapping("/ids/{id}/image-url")
    @Operation(summary = "60-second signed URL for an ID image (logged)", description = "Roles: staff, admin.")
    public Map<String, Object> idImage(Authentication a, @PathVariable UUID id) { return ids.imageUrl(Auth.id(a), id); }

    @PostMapping("/ids/{id}/review")
    @Operation(summary = "Approve or reject an ID (SIMULATED verification)", description = "Roles: staff, admin. A reason is required to reject.")
    public Map<String, Object> review(Authentication a, @PathVariable UUID id, @RequestBody ReviewIn body) {
        return ids.review(Auth.id(a), id, body.approved(), body.reason());
    }
}
