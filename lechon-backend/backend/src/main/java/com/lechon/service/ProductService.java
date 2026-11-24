package com.lechon.service;

import com.lechon.common.ApiException;
import com.lechon.web.Dtos.ComponentIn;
import com.lechon.web.Dtos.ProductIn;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {
    private final JdbcTemplate jdbc;
    private final ActivityLogService logs;

    public ProductService(JdbcTemplate jdbc, ActivityLogService logs) { this.jdbc = jdbc; this.logs = logs; }

    public List<Map<String, Object>> list(boolean includeInactive) {
        var rows = jdbc.queryForList("select id, name, description, is_active, sort_order from products"
                + (includeInactive ? "" : " where is_active") + " order by sort_order, name");
        for (var r : rows) {
            r.put("components", jdbc.queryForList("""
                select c.component_id, p.name, c.quantity from product_components c
                join products p on p.id = c.component_id where c.product_id = ? order by p.name""", r.get("id")));
        }
        return rows;
    }

    @Transactional
    public Map<String, Object> create(UUID admin, ProductIn in) {
        UUID id = jdbc.queryForObject("insert into products(name, description, sort_order) values (?,?,coalesce(?,100)) returning id",
                UUID.class, in.name(), in.description() == null ? "" : in.description(), in.sortOrder());
        setComponents(id, in.components());
        logs.log(admin, "product_created", "products", id, Map.of("name", in.name()));
        return Map.of("id", id);
    }

    @Transactional
    public void update(UUID admin, UUID id, ProductIn in) {
        int n = jdbc.update("update products set name = ?, description = coalesce(?, description), sort_order = coalesce(?, sort_order) where id = ?",
                in.name(), in.description(), in.sortOrder(), id);
        if (n == 0) throw ApiException.notFound("Product not found");
        if (in.components() != null) setComponents(id, in.components());
        logs.log(admin, "product_updated", "products", id, Map.of("name", in.name()));
    }

    public void setActive(UUID admin, UUID id, boolean active) {
        if (jdbc.update("update products set is_active = ? where id = ?", active, id) == 0) throw ApiException.notFound("Product not found");
        logs.log(admin, active ? "product_activated" : "product_deactivated", "products", id, Map.of());
    }

    /** Fails with 409 (see ApiErrors) when the product appears in orders: deactivate it instead. */
    public void delete(UUID admin, UUID id) {
        if (jdbc.update("delete from products where id = ?", id) == 0) throw ApiException.notFound("Product not found");
        logs.log(admin, "product_deleted", "products", id, Map.of());
    }

    private void setComponents(UUID productId, List<ComponentIn> comps) {
        if (comps == null) return;
        jdbc.update("delete from product_components where product_id = ?", productId);
        for (var c : comps) jdbc.update("insert into product_components(product_id, component_id, quantity) values (?,?,?)", productId, c.componentId(), c.quantity());
    }
}
