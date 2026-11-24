package com.lechon.ordering.repository;

import java.util.Optional;
import java.util.UUID;
import com.lechon.ordering.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, UUID> {
    Page<Product> findByActiveTrueAndCategory_ActiveTrue(Pageable pageable);
    Page<Product> findByActiveTrueAndCategory_ActiveTrueAndCategory_Id(UUID categoryId, Pageable pageable);
    Optional<Product> findByIdAndActiveTrueAndCategory_ActiveTrue(UUID id);
    Page<Product> findByCategory_Id(UUID categoryId, Pageable pageable);
}
