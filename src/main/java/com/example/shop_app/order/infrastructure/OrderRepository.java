package com.example.shop_app.order.infrastructure;

import com.example.shop_app.order.domain.Order;
import com.example.shop_app.order.domain.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID>, JpaSpecificationExecutor<Order> {
    Optional<Order> findByOrderNumber(String orderNumber);
    Optional<Order> findByCheckoutKey(String checkoutKey);
    long countByStatus(OrderStatus status);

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
    List<Order> findAllWithItemsById(@Param("ids")Collection<UUID> ids);

    interface RevenueProjection{
        String getCurrency();
        BigDecimal getAmount();
    }

    @Query("""
        SELECT o.currency AS currency, SUM(o.totalAmount) AS amount
        FROM Order o
        WHERE o.status = :status
        GROUP BY o.currency
        ORDER BY o.currency
    """)
    List<RevenueProjection> calculateRevenueByCurrency(@Param("status") OrderStatus status);


    interface OrderNumberProjection{
        UUID getId();
        String getOrderNumber();
    }

    @Query("""
            SELECT o.id AS id, o.orderNumber AS orderNumber
            FROM Order o
            WHERE o.id IN :ids
    """)
    List<OrderNumberProjection> findOrderNumbersByIds(@Param("ids") Collection<UUID> ids);



}
