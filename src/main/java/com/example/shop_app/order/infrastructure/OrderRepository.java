package com.example.shop_app.order.infrastructure;

import com.example.shop_app.order.domain.Order;
import com.example.shop_app.order.domain.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID>, JpaSpecificationExecutor<Order> {
    Optional<Order> findByOrderNumber(String orderNumber);
    Optional<Order> findByCheckoutKey(String checkoutKey);

    @EntityGraph(attributePaths = "items")
    List<Order> findByCustomerIdAndGuestFalseOrderByCreatedAtDesc(UUID customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
        SELECT o.id
        FROM Order o
        WHERE o.status = :status
            AND o.expiresAt <= :now
        ORDER BY o.expiresAt ASC, o.id ASC 
    """)
    List<UUID> findExpiredOrderIds(
            @Param("status") OrderStatus status,
            @Param("now") Instant now,
            Pageable pageable
            );

    @EntityGraph(attributePaths = "items")
    @Query("SELECT DISTINCT o from Order o WHERE o.id IN :ids")
    List<Order> findAllWithItemsById(@Param("id")Collection<UUID> ids);
}
