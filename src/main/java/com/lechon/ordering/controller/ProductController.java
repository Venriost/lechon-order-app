package com.lechon.ordering.controller;

import java.util.Map;
import java.util.UUID;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.response.ProductResponse;
import com.lechon.ordering.service.ProductService;
import com.lechon.ordering.util.PageableFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
@Tag(name = "7. Products (customer)")
public class ProductController {
    static final Map<String, String> SORTS = Map.of("name", "name", "price", "price", "createdAt", "createdAt");
    private final ProductService service;
    private final PageableFactory pages;

    public ProductController(ProductService service, PageableFactory pages) { this.service = service; this.pages = pages; }

    @GetMapping
    @Operation(summary = "List active products", description = "Optional categoryId filter. Sort fields: name, price, createdAt. Variants are returned on the detail endpoint.")
    public PageResponse<ProductResponse> list(@RequestParam(required = false) UUID categoryId,
                                              @RequestParam(defaultValue = "0") int page, @RequestParam(required = false) Integer size,
                                              @RequestParam(required = false) String sort, @RequestParam(required = false) String direction) {
        return service.listActive(categoryId, pages.create(page, size, sort, direction, SORTS, "name", false));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an active product with its active variants")
    public ProductResponse get(@PathVariable UUID id) { return service.getActive(id); }
}
