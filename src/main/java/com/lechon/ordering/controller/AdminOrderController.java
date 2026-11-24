package com.lechon.ordering.controller;

import java.util.UUID;
import com.lechon.ordering.entity.OrderStatus;
import com.lechon.ordering.request.OrderStatusRequest;
import com.lechon.ordering.response.OrderResponse;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.service.OrderService;
import com.lechon.ordering.util.PageableFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/orders")
@Tag(name = "11. Orders (admin)")
public class AdminOrderController {
    private final OrderService service;
    private final PageableFactory pages;

    public AdminOrderController(OrderService service, PageableFactory pages) { this.service = service; this.pages = pages; }

    @GetMapping
    @Operation(summary = "List all orders", description = "Optional status filter. Sort fields: createdAt, deliveryDate, status, total.")
    public PageResponse<OrderResponse> list(@RequestParam(required = false) OrderStatus status,
                                            @RequestParam(defaultValue = "0") int page, @RequestParam(required = false) Integer size,
                                            @RequestParam(required = false) String sort, @RequestParam(required = false) String direction) {
        return service.adminList(status, pages.create(page, size, sort, direction, OrderController.SORTS, "createdAt", true));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get any order, with delivery details and status history")
    public OrderResponse get(@PathVariable UUID id) { return service.adminGet(id); }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update order status",
            description = "Allowed: PENDING->CONFIRMED|CANCELLED, CONFIRMED->PREPARING|CANCELLED, PREPARING->READY_FOR_DELIVERY|CANCELLED, READY_FOR_DELIVERY->OUT_FOR_DELIVERY, OUT_FOR_DELIVERY->DELIVERED. Anything else is 409.")
    public OrderResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody OrderStatusRequest request) {
        return service.adminUpdateStatus(id, request.status());
    }
}
