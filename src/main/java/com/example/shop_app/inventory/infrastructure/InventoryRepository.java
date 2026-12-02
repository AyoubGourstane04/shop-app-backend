package com.example.shop_app.inventory.infrastructure;

import com.example.shop_app.catalog.domain.ProductStatus;
import com.example.shop_app.inventory.domain.Inventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, UUID> {
    Optional<Inventory> findByProductId(UUID productId);
    List<Inventory> findByProductIdIn(Collection<UUID> productIds);
    boolean existsByProductId(UUID productId);


    // ATOMIC RESERVE
    @Modifying(flushAutomatically = true)
    @Query("""
        UPDATE Inventory i
        SET i.availableQuantity = i.availableQuantity - :quantity,
            i.reservedQuantity = i.reservedQuantity + :quantity,
            i.version = i.version + 1,
            i.updatedAt = CURRENT_TIMESTAMP
        WHERE i.productId = :productId AND i.availableQuantity >= :quantity
    """)
    int reserveStock(@Param("productId") UUID productId, @Param("quantity") int quantity);

    // ATOMIC RELEASE
    @Modifying(flushAutomatically = true)
    @Query("""
        UPDATE Inventory i
        SET i.availableQuantity = i.availableQuantity + :quantity,
            i.reservedQuantity = i.reservedQuantity - :quantity,
            i.version = i.version + 1,
            i.updatedAt = CURRENT_TIMESTAMP
        WHERE i.productId = :productId AND i.reservedQuantity >= :quantity
    """)
    int releaseStock(@Param("productId") UUID productId, @Param("quantity") int quantity);

    // ATOMIC COMMIT
    @Modifying(flushAutomatically = true)
    @Query("""
        UPDATE Inventory i
        SET  i.reservedQuantity = i.reservedQuantity - :quantity,
            i.version = i.version + 1,
            i.updatedAt = CURRENT_TIMESTAMP
        WHERE i.productId = :productId AND i.reservedQuantity >= :quantity
    """)
    int commitStock(@Param("productId") UUID productId, @Param("quantity") int quantity);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Inventory i WHERE i.productId = :productId")
    Optional<Inventory> findByProductIdForUpdate(@Param("productId") UUID productId);

    @Query("""
        SELECT COUNT(i) FROM Inventory i
        WHERE i.availableQuantity > 0
            AND  i.availableQuantity <= :threshold
            AND EXISTS (
                SELECT p.id FROM Product p
                WHERE p.id = i.productId
                AND p.status = :status
            )
    """)
    long countLowStock(
            @Param("threshold") int threshold,
            @Param("status") ProductStatus status
    );

    @Query("""
        SELECT COUNT(i) FROM Inventory i
        WHERE i.availableQuantity = 0
            AND EXISTS (
                SELECT p.id FROM Product p
                WHERE p.id = i.productId
                AND p.status = :status
            )
    """)
    long countSoldOut(
            @Param("status") ProductStatus status
    );


}
