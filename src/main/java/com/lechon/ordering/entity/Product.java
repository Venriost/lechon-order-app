package com.lechon.ordering.entity;

import java.math.BigDecimal;
import jakarta.persistence.*;

@Entity
@Table(name = "products", indexes = @Index(name = "idx_products_category_active", columnList = "category_id, active"))
public class Product extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private ProductCategory category;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 1000)
    private String description;

    /** Base price. May be null when the product is sold only through variants. */
    @Column(precision = 12, scale = 2)
    private BigDecimal price;

    @Column(length = 500)
    private String imageReference;

    /** Active means available to order. Inactive products are hidden from customers, never deleted. */
    @Column(nullable = false)
    private boolean active = true;

    public ProductCategory getCategory() { return category; }
    public void setCategory(ProductCategory category) { this.category = category; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getImageReference() { return imageReference; }
    public void setImageReference(String imageReference) { this.imageReference = imageReference; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
