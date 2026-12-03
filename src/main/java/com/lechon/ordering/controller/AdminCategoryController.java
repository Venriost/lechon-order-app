package com.lechon.ordering.controller;

import java.util.UUID;
import com.lechon.ordering.request.CategoryRequest;
import com.lechon.ordering.response.CategoryResponse;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.service.CategoryService;
import com.lechon.ordering.util.PageableFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/categories")
@Tag(name = "6. Categories (admin)")
public class AdminCategoryController {
    private final CategoryService service;
    private final PageableFactory pages;

    public AdminCategoryController(CategoryService service, PageableFactory pages) { this.service = service; this.pages = pages; }

    @GetMapping
    @Operation(summary = "List all categories, including inactive")
    public PageResponse<CategoryResponse> list(@RequestParam(defaultValue = "0") int page, @RequestParam(required = false) Integer size,
                                               @RequestParam(required = false) String sort, @RequestParam(required = false) String direction) {
        return service.listAll(pages.create(page, size, sort, direction, CategoryController.SORTS, "name", false));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get any category")
    public CategoryResponse get(@PathVariable UUID id) { return service.get(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a category",
            description = "maxUnitsPerOrder caps the total units of this category in one order (e.g. set 5 on the Lechon category). Leave empty for no cap. The cap is enforced only for categories where it is set. "
                    + "maxUnitsPerCustomerPerDay caps the units of this category one customer can have for the same delivery date across all their orders (cancelled orders do not count). Leave empty for no cap.")
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request) { return service.create(request); }

    @PutMapping("/{id}")
    @Operation(summary = "Update a category", description = "Send active=true to reactivate. Omitting active leaves it unchanged.")
    public CategoryResponse update(@PathVariable UUID id, @Valid @RequestBody CategoryRequest request) { return service.update(id, request); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Deactivate a category", description = "Soft deactivation; order history is preserved.")
    public void deactivate(@PathVariable UUID id) { service.deactivate(id); }
}
