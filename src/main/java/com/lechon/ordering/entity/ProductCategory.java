package com.lechon.ordering.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "product_categories")
public class ProductCategory extends BaseEntity {
    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    /** Optional cap on total units of this category in one order. Null means no cap. */
    private Integer maxUnitsPerOrder;

    /**
     * Optional cap on units of this category one customer can have for a single delivery date, across all of
     * their orders (cancelled orders do not count). Null means no cap.
     */
    private Integer maxUnitsPerCustomerPerDay;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Integer getMaxUnitsPerOrder() { return maxUnitsPerOrder; }
    public void setMaxUnitsPerOrder(Integer maxUnitsPerOrder) { this.maxUnitsPerOrder = maxUnitsPerOrder; }
    public Integer getMaxUnitsPerCustomerPerDay() { return maxUnitsPerCustomerPerDay; }
    public void setMaxUnitsPerCustomerPerDay(Integer v) { this.maxUnitsPerCustomerPerDay = v; }
}
