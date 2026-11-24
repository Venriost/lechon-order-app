package com.lechon.ordering.controller;

import java.util.UUID;
import com.lechon.ordering.request.ProductRequest;
import com.lechon.ordering.request.VariantRequest;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.response.ProductResponse;
import com.lechon.ordering.response.VariantResponse;
import com.lechon.ordering.service.ProductService;
import com.lechon.ordering.util.PageableFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/products")
@Tag(name = "8. Products and variants (admin)")
public class AdminProductController {
    private final ProductService service;
    private final PageableFactory pages;

    public AdminProductController(ProductService service, PageableFactory pages) { this.service = service; this.pages = pages; }

    @GetMapping
    @Operation(summary = "List all products, including inactive")
    public PageResponse<ProductResponse> list(@RequestParam(required = false) UUID categoryId,
                                              @RequestParam(defaultValue = "0") int page, @RequestParam(required = false) Integer size,
                                              @RequestParam(required = false) String sort, @RequestParam(required = false) String direction) {
        return service.adminList(categoryId, pages.create(page, size, sort, direction, ProductController.SORTS, "name", false));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get any product with all its variants")
    public ProductResponse get(@PathVariable UUID id) { return service.adminGet(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a product", description = "price is optional when the product is sold through variants.")
    public ProductResponse create(@Valid @RequestBody ProductRequest request) { return service.create(request); }

    @PutMapping("/{id}")
    @Operation(summary = "Update a product", description = "Send active=true to reactivate. Omitting active leaves it unchanged.")
    public ProductResponse update(@PathVariable UUID id, @Valid @RequestBody ProductRequest request) { return service.update(id, request); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Deactivate a product", description = "Soft deactivation; products are never deleted.")
    public void deactivate(@PathVariable UUID id) { service.deactivate(id); }

    @PostMapping("/{productId}/variants")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a variant", description = "If price is omitted the product price applies.")
    public VariantResponse createVariant(@PathVariable UUID productId, @Valid @RequestBody VariantRequest request) {
        return service.createVariant(productId, request);
    }

    @PutMapping("/{productId}/variants/{variantId}")
    @Operation(summary = "Update a variant")
    public VariantResponse updateVariant(@PathVariable UUID productId, @PathVariable UUID variantId,
                                         @Valid @RequestBody VariantRequest request) {
        return service.updateVariant(productId, variantId, request);
    }

    @DeleteMapping("/{productId}/variants/{variantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Deactivate a variant")
    public void deactivateVariant(@PathVariable UUID productId, @PathVariable UUID variantId) {
        service.deactivateVariant(productId, variantId);
    }
}
