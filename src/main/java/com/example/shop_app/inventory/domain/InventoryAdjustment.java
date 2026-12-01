package com.example.shop_app.inventory.domain;

import com.example.shop_app.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "inventory_adjustments")
@Getter
@Setter
@NoArgsConstructor
public class InventoryAdjustment extends BaseEntity {

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "admin_id", nullable = false)
    private UUID adminId;


    @Column(name = "idempotency_key", nullable = false, length = 128, unique = true)
    private String idempotencyKey;

    @Column(nullable = false)
    private int delta;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "available_after ", nullable = false)
    private int availableAfter;

    @Column(name = "reserved_after ", nullable = false)
    private int reservedAfter;

    public InventoryAdjustment(
            UUID productId,
            UUID adminId,
            String idempotencyKey,
            int delta,
            String reason,
            int availableAfter,
            int reservedAfter
    ){
        this.productId = productId;
        this.adminId = adminId;
        this.idempotencyKey = idempotencyKey;
        this.delta = delta;
        this.reason = reason;
        this.availableAfter = availableAfter;
        this.reservedAfter = reservedAfter;
    }








}
