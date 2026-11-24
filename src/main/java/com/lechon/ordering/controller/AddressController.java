package com.lechon.ordering.controller;

import java.util.Map;
import java.util.UUID;
import com.lechon.ordering.request.AddressRequest;
import com.lechon.ordering.response.AddressResponse;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.service.AddressService;
import com.lechon.ordering.util.PageableFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/addresses")
@Tag(name = "9. Delivery addresses", description = "Customers only see and change their own addresses.")
public class AddressController {
    private static final Map<String, String> SORTS = Map.of("createdAt", "createdAt", "label", "label");
    private final AddressService service;
    private final PageableFactory pages;

    public AddressController(AddressService service, PageableFactory pages) { this.service = service; this.pages = pages; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Save an address", description = "Latitude -90..90, longitude -180..180.")
    public AddressResponse create(@Valid @RequestBody AddressRequest request) { return service.create(request); }

    @GetMapping
    @Operation(summary = "List my addresses", description = "Sort fields: createdAt, label.")
    public PageResponse<AddressResponse> list(@RequestParam(defaultValue = "0") int page, @RequestParam(required = false) Integer size,
                                              @RequestParam(required = false) String sort, @RequestParam(required = false) String direction) {
        return service.list(pages.create(page, size, sort, direction, SORTS, "createdAt", true));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get my address")
    public AddressResponse get(@PathVariable UUID id) { return service.get(id); }

    @PutMapping("/{id}")
    @Operation(summary = "Update my address", description = "Existing orders keep the address they were placed with.")
    public AddressResponse update(@PathVariable UUID id, @Valid @RequestBody AddressRequest request) { return service.update(id, request); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete my address", description = "409 while an order using it is still in progress. Past orders keep their delivery snapshot.")
    public void delete(@PathVariable UUID id) { service.delete(id); }
}
