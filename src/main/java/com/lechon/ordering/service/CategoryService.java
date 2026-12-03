package com.lechon.ordering.service;

import java.util.UUID;
import com.lechon.ordering.entity.ProductCategory;
import com.lechon.ordering.repository.ProductCategoryRepository;
import com.lechon.ordering.request.CategoryRequest;
import com.lechon.ordering.response.CategoryResponse;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.util.Errors;
import com.lechon.ordering.util.Mappers;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {
    private final ProductCategoryRepository categories;

    public CategoryService(ProductCategoryRepository categories) { this.categories = categories; }

    @Transactional(readOnly = true)
    public PageResponse<CategoryResponse> listActive(Pageable p) {
        return PageResponse.of(categories.findByActiveTrue(p), Mappers::category);
    }

    @Transactional(readOnly = true)
    public CategoryResponse getActive(UUID id) {
        return Mappers.category(categories.findByIdAndActiveTrue(id).orElseThrow(() -> Errors.notFound("Category not found")));
    }

    @Transactional(readOnly = true)
    public PageResponse<CategoryResponse> listAll(Pageable p) {
        return PageResponse.of(categories.findAll(p), Mappers::category);
    }

    @Transactional(readOnly = true)
    public CategoryResponse get(UUID id) { return Mappers.category(find(id)); }

    @Transactional
    public CategoryResponse create(CategoryRequest r) {
        String name = r.name().trim();
        if (categories.existsByNameIgnoreCase(name)) throw Errors.conflict("A category with this name already exists");
        ProductCategory c = new ProductCategory();
        apply(c, r, name);
        c.setActive(r.active() == null || r.active());
        return Mappers.category(categories.save(c));
    }

    @Transactional
    public CategoryResponse update(UUID id, CategoryRequest r) {
        ProductCategory c = find(id);
        String name = r.name().trim();
        if (categories.existsByNameIgnoreCaseAndIdNot(name, id)) throw Errors.conflict("A category with this name already exists");
        apply(c, r, name);
        if (r.active() != null) c.setActive(r.active());
        return Mappers.category(categories.save(c));
    }

    /** Soft deactivation. Existing orders keep their history. */
    @Transactional
    public void deactivate(UUID id) {
        ProductCategory c = find(id);
        c.setActive(false);
        categories.save(c);
    }

    private void apply(ProductCategory c, CategoryRequest r, String name) {
        c.setName(name);
        c.setDescription(r.description());
        c.setMaxUnitsPerOrder(r.maxUnitsPerOrder());
        c.setMaxUnitsPerCustomerPerDay(r.maxUnitsPerCustomerPerDay());
    }

    private ProductCategory find(UUID id) {
        return categories.findById(id).orElseThrow(() -> Errors.notFound("Category not found"));
    }
}
