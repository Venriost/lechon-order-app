package com.lechon.ordering.service;

import java.util.List;
import java.util.UUID;
import com.lechon.ordering.entity.Product;
import com.lechon.ordering.entity.ProductCategory;
import com.lechon.ordering.entity.ProductVariant;
import com.lechon.ordering.repository.ProductCategoryRepository;
import com.lechon.ordering.repository.ProductRepository;
import com.lechon.ordering.repository.ProductVariantRepository;
import com.lechon.ordering.request.ProductRequest;
import com.lechon.ordering.request.VariantRequest;
import com.lechon.ordering.response.PageResponse;
import com.lechon.ordering.response.ProductResponse;
import com.lechon.ordering.response.VariantResponse;
import com.lechon.ordering.util.Errors;
import com.lechon.ordering.util.Mappers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {
    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final ProductCategoryRepository categories;

    public ProductService(ProductRepository products, ProductVariantRepository variants,
                          ProductCategoryRepository categories) {
        this.products = products; this.variants = variants; this.categories = categories;
    }

    // ---- customer browsing: active products in active categories, active variants only ----

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> listActive(UUID categoryId, Pageable p) {
        Page<Product> page = categoryId == null ? products.findByActiveTrueAndCategory_ActiveTrue(p)
                : products.findByActiveTrueAndCategory_ActiveTrueAndCategory_Id(categoryId, p);
        return PageResponse.of(page, pr -> Mappers.product(pr, null));
    }

    @Transactional(readOnly = true)
    public ProductResponse getActive(UUID id) {
        Product p = products.findByIdAndActiveTrueAndCategory_ActiveTrue(id)
                .orElseThrow(() -> Errors.notFound("Product not found"));
        return Mappers.product(p, variants.findByProductIdAndActiveTrueOrderByNameAsc(id).stream().map(Mappers::variant).toList());
    }

    // ---- admin ----

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> adminList(UUID categoryId, Pageable p) {
        Page<Product> page = categoryId == null ? products.findAll(p) : products.findByCategory_Id(categoryId, p);
        return PageResponse.of(page, pr -> Mappers.product(pr, null));
    }

    @Transactional(readOnly = true)
    public ProductResponse adminGet(UUID id) { return withAllVariants(find(id)); }

    @Transactional
    public ProductResponse create(ProductRequest r) {
        Product p = new Product();
        apply(p, r);
        p.setActive(r.active() == null || r.active());
        return withAllVariants(products.save(p));
    }

    @Transactional
    public ProductResponse update(UUID id, ProductRequest r) {
        Product p = find(id);
        apply(p, r);
        if (r.active() != null) p.setActive(r.active());
        return withAllVariants(products.save(p));
    }

    /** Soft deactivation: products referenced by order history are never deleted. */
    @Transactional
    public void deactivate(UUID id) {
        Product p = find(id);
        p.setActive(false);
        products.save(p);
    }

    @Transactional
    public VariantResponse createVariant(UUID productId, VariantRequest r) {
        Product p = find(productId);
        String name = r.name().trim();
        if (variants.existsByProductIdAndNameIgnoreCase(productId, name))
            throw Errors.conflict("This product already has a variant with that name");
        ProductVariant v = new ProductVariant();
        v.setProduct(p);
        v.setName(name);
        v.setPrice(r.price());
        v.setActive(r.active() == null || r.active());
        return Mappers.variant(variants.save(v));
    }

    @Transactional
    public VariantResponse updateVariant(UUID productId, UUID variantId, VariantRequest r) {
        ProductVariant v = findVariant(productId, variantId);
        String name = r.name().trim();
        if (variants.existsByProductIdAndNameIgnoreCaseAndIdNot(productId, name, variantId))
            throw Errors.conflict("This product already has a variant with that name");
        v.setName(name);
        v.setPrice(r.price());
        if (r.active() != null) v.setActive(r.active());
        return Mappers.variant(variants.save(v));
    }

    @Transactional
    public void deactivateVariant(UUID productId, UUID variantId) {
        ProductVariant v = findVariant(productId, variantId);
        v.setActive(false);
        variants.save(v);
    }

    private void apply(Product p, ProductRequest r) {
        ProductCategory category = categories.findById(r.categoryId())
                .orElseThrow(() -> Errors.notFound("Category not found"));
        p.setCategory(category);
        p.setName(r.name().trim());
        p.setDescription(r.description());
        p.setPrice(r.price());
        p.setImageReference(r.imageReference());
    }

    private ProductResponse withAllVariants(Product p) {
        List<VariantResponse> list = variants.findByProductIdOrderByNameAsc(p.getId()).stream().map(Mappers::variant).toList();
        return Mappers.product(p, list);
    }

    private Product find(UUID id) {
        return products.findById(id).orElseThrow(() -> Errors.notFound("Product not found"));
    }

    private ProductVariant findVariant(UUID productId, UUID variantId) {
        return variants.findByIdAndProductId(variantId, productId).orElseThrow(() -> Errors.notFound("Variant not found"));
    }
}
