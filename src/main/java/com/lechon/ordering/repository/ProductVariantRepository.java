package com.lechon.ordering.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.lechon.ordering.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, UUID> {
    List<ProductVariant> findByProductIdOrderByNameAsc(UUID productId);
    List<ProductVariant> findByProductIdAndActiveTrueOrderByNameAsc(UUID productId);
    Optional<ProductVariant> findByIdAndProductId(UUID id, UUID productId);
    boolean existsByProductId(UUID productId);
    boolean existsByProductIdAndActiveTrue(UUID productId);
    boolean existsByProductIdAndNameIgnoreCase(UUID productId, String name);
    boolean existsByProductIdAndNameIgnoreCaseAndIdNot(UUID productId, String name, UUID id);
}
