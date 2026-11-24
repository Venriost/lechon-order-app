package com.lechon.ordering.controller;

import java.util.Map;
import java.util.UUID;
import com.lechon.ordering.response.CustomerResponse;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.service.AdminCustomerService;
import com.lechon.ordering.util.PageableFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/customers")
@Tag(name = "14. Customers (admin)")
public class AdminCustomerController {
    private static final Map<String, String> SORTS = Map.of("createdAt", "createdAt", "email", "email", "lastName", "lastName");
    private final AdminCustomerService service;
    private final PageableFactory pages;

    public AdminCustomerController(AdminCustomerService service, PageableFactory pages) { this.service = service; this.pages = pages; }

    @GetMapping
    @Operation(summary = "List customers", description = "Basic account info only; no credentials or ID numbers. Sort fields: createdAt, email, lastName.")
    public PageResponse<CustomerResponse> list(@RequestParam(defaultValue = "0") int page, @RequestParam(required = false) Integer size,
                                               @RequestParam(required = false) String sort, @RequestParam(required = false) String direction) {
        return service.list(pages.create(page, size, sort, direction, SORTS, "createdAt", true));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a customer")
    public CustomerResponse get(@PathVariable UUID id) { return service.get(id); }
}
