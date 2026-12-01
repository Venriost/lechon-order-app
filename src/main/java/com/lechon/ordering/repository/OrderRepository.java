package com.lechon.ordering.repository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import com.lechon.ordering.entity.Order;
import com.lechon.ordering.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    Page<Order> findByUserId(UUID userId, Pageable pageable);
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);
    Optional<Order> findByIdAndUserId(UUID id, UUID userId);
    Optional<Order> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);
    boolean existsBySourceAddressIdAndStatusNotIn(UUID sourceAddressId, Collection<OrderStatus> statuses);
}
