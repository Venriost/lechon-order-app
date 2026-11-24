package com.lechon.ordering.controller;

import java.util.Map;
import java.util.UUID;
import com.lechon.ordering.response.CategoryResponse;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.service.CategoryService;
import com.lechon.ordering.util.PageableFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/categories")
@Tag(name = "5. Categories (customer)")
public class CategoryController {
    static final Map<String, String> SORTS = Map.of("name", "name", "createdAt", "createdAt");
    private final CategoryService service;
    private final PageableFactory pages;

    public CategoryController(CategoryService service, PageableFactory pages) { this.service = service; this.pages = pages; }

    @GetMapping
    @Operation(summary = "List active categories", description = "Requires login. Sort fields: name, createdAt.")
    public PageResponse<CategoryResponse> list(@RequestParam(defaultValue = "0") int page, @RequestParam(required = false) Integer size,
                                               @RequestParam(required = false) String sort, @RequestParam(required = false) String direction) {
        return service.listActive(pages.create(page, size, sort, direction, SORTS, "name", false));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an active category")
    public CategoryResponse get(@PathVariable UUID id) { return service.getActive(id); }
}
