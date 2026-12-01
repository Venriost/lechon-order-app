package com.lechon.ordering.controller;

import java.util.Map;
import java.util.UUID;
import com.lechon.ordering.request.OrderRequest;
import com.lechon.ordering.response.OrderResponse;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.service.OrderService;
import com.lechon.ordering.util.PageableFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "10. Orders (customer)")
public class OrderController {
    static final Map<String, String> SORTS = Map.of("createdAt", "createdAt", "deliveryDate", "deliveryDate", "status", "status", "total", "total");
    private final OrderService service;
    private final PageableFactory pages;

    public OrderController(OrderService service, PageableFactory pages) { this.service = service; this.pages = pages; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Place an order",
            description = "Requires an APPROVED ID verification. Prices, PHP 100 delivery fee and totals are calculated by the server. Delivery must be at least 48 hours ahead (Asia/Manila). Per-category unit caps (e.g. lechon) apply. Quantity is 1 to 100 per item. Send an optional Idempotency-Key header (max 64 characters) so a repeated request returns the same order instead of creating a duplicate.")
    public OrderResponse create(@Valid @RequestBody OrderRequest request,
                                @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return service.create(request, idempotencyKey);
    }

    @GetMapping
    @Operation(summary = "List my orders", description = "Sort fields: createdAt, deliveryDate, status, total.")
    public PageResponse<OrderResponse> list(@RequestParam(defaultValue = "0") int page, @RequestParam(required = false) Integer size,
                                            @RequestParam(required = false) String sort, @RequestParam(required = false) String direction) {
        return service.listOwn(pages.create(page, size, sort, direction, SORTS, "createdAt", true));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get my order")
    public OrderResponse get(@PathVariable UUID id) { return service.getOwn(id); }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel my order", description = "Only PENDING/CONFIRMED orders, and only if at least 24 hours remain before delivery (409 otherwise). If the order was already paid, its payment is marked REFUNDED (simulated; no money moves).")
    public OrderResponse cancel(@PathVariable UUID id) { return service.cancelOwn(id); }
}
