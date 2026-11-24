package com.lechon.ordering.repository;

import java.util.Optional;
import java.util.UUID;
import com.lechon.ordering.entity.ProductCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductCategoryRepository extends JpaRepository<ProductCategory, UUID> {
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
    Page<ProductCategory> findByActiveTrue(Pageable pageable);
    Optional<ProductCategory> findByIdAndActiveTrue(UUID id);
}
