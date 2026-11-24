package com.lechon.ordering.entity;

import java.math.BigDecimal;
import jakarta.persistence.*;

@Entity
@Table(name = "product_variants",
        uniqueConstraints = @UniqueConstraint(name = "uk_variant_product_name", columnNames = {"product_id", "name"}),
        indexes = @Index(name = "idx_variants_product", columnList = "product_id"))
public class ProductVariant extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, length = 100)
    private String name;

    /** Variant price; when null the product's base price applies. */
    @Column(precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private boolean active = true;

    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
