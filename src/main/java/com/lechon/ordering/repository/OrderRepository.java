package com.lechon.ordering.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import com.lechon.ordering.entity.Order;
import com.lechon.ordering.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    Page<Order> findByUserId(UUID userId, Pageable pageable);
    Page<Order> findByStatus(OrderStatus status, Pageable pageable);
    Optional<Order> findByIdAndUserId(UUID id, UUID userId);
    Optional<Order> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);
    /** Units of one category this customer already has for a delivery date. Cancelled orders are not counted. */
    @Query("""
            select coalesce(sum(i.quantity), 0L) from OrderItem i
            where i.order.user.id = :userId and i.order.deliveryDate = :date
              and i.order.status <> com.lechon.ordering.entity.OrderStatus.CANCELLED
              and i.product.category.id = :categoryId""")
    long unitsOfCategoryForDelivery(@Param("userId") UUID userId, @Param("date") LocalDate date,
                                    @Param("categoryId") UUID categoryId);
    boolean existsBySourceAddressIdAndStatusNotIn(UUID sourceAddressId, Collection<OrderStatus> statuses);
}
