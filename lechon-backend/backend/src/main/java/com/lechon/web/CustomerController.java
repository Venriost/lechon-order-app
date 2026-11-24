package com.lechon.web;

import com.lechon.common.Auth;
import com.lechon.service.IdService;
import com.lechon.service.OrderService;
import com.lechon.service.PaymentService;
import com.lechon.service.QuoteService;
import com.lechon.web.Dtos.CreateOrder;
import com.lechon.web.Dtos.PaymentIn;
import com.lechon.web.Dtos.SimulateIn;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Customer endpoints. There is intentionally NO update/delete for orders. */
@RestController
@Tag(name = "Customer")
public class CustomerController {
    private final OrderService orders;
    private final QuoteService quotes;
    private final PaymentService payments;
    private final IdService ids;

    public CustomerController(OrderService orders, QuoteService quotes, PaymentService payments, IdService ids) {
        this.orders = orders; this.quotes = quotes; this.payments = payments; this.ids = ids;
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Place an order (order + items + delivery in one request)",
        description = "Roles: customer. Requires 2+ days notice and a delivery time between 5:00 AM and 9:00 PM. Customers cannot send prices or fees.")
    public Map<String, Object> create(Authentication a, @Valid @RequestBody CreateOrder body) {
        return orders.create(Auth.id(a), body);
    }

    @GetMapping("/orders")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "My orders", description = "Roles: customer (own orders only).")
    public List<Map<String, Object>> mine(Authentication a) { return orders.listMine(Auth.id(a)); }

    @GetMapping("/orders/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER','STAFF','ADMIN')")
    @Operation(summary = "Order detail with items, delivery, quote and payments", description = "Roles: customer (own), staff, admin.")
    public Map<String, Object> one(Authentication a, @PathVariable UUID id) { return orders.get(id, Auth.id(a), Auth.isStaff(a)); }

    @PostMapping("/orders/{id}/quote/accept")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Accept the active quote", description = "Roles: customer (own). Quote and order status change in one transaction.")
    public Map<String, Object> accept(Authentication a, @PathVariable UUID id) { return quotes.respond(Auth.id(a), id, true); }

    @PostMapping("/orders/{id}/quote/decline")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Decline the active quote", description = "Roles: customer (own).")
    public Map<String, Object> decline(Authentication a, @PathVariable UUID id) { return quotes.respond(Auth.id(a), id, false); }

    @PostMapping("/orders/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Start a SIMULATED payment (also used to retry after a failure)", description = "Roles: customer (own). No money moves.")
    public Map<String, Object> pay(Authentication a, @PathVariable UUID id, @Valid @RequestBody PaymentIn body) {
        return payments.start(Auth.id(a), id, body.method());
    }

    @PostMapping("/payments/{id}/simulate")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Run the SIMULATED card checkout", description = "Roles: customer (own). outcome=success marks it paid and moves the order to paid; outcome=fail records a simulated failure so the customer can retry.")
    public Map<String, Object> simulate(Authentication a, @PathVariable UUID id, @Valid @RequestBody SimulateIn body) {
        return payments.simulate(Auth.id(a), id, body.outcome());
    }

    @PostMapping("/orders/{id}/confirm-receipt")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Confirm the order was received", description = "Roles: customer (own). Only after delivered. Does not allow editing the order.")
    public Map<String, Object> confirm(Authentication a, @PathVariable UUID id) { return orders.confirmReceipt(Auth.id(a), id); }

    @GetMapping("/orders/{id}/tracking")
    @PreAuthorize("hasAnyRole('CUSTOMER','STAFF','ADMIN')")
    @Operation(summary = "SIMULATED delivery tracking", description = "Roles: customer (own), staff, admin. Sample route only; no device or rider location.")
    public Map<String, Object> tracking(Authentication a, @PathVariable UUID id) { return orders.tracking(id, Auth.id(a), Auth.isStaff(a)); }

    @PostMapping(value = "/ids", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Submit an ID (dummy documents only; verification is SIMULATED)",
        description = "Roles: customer. Stored in a private bucket; the ID number is encrypted before saving.")
    public Map<String, Object> uploadId(Authentication a, @RequestParam String idType, @RequestParam String idNumber,
                                        @RequestPart("file") MultipartFile file) throws IOException {
        return ids.upload(Auth.id(a), idType, idNumber, file);
    }

    @GetMapping("/ids/mine")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "My ID submissions and review status", description = "Roles: customer.")
    public List<Map<String, Object>> myIds(Authentication a) { return ids.mine(Auth.id(a)); }
}
