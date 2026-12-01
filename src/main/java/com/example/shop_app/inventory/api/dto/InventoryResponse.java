package com.example.shop_app.inventory.api.dto;

import com.example.shop_app.inventory.domain.Inventory;

import java.util.UUID;

public record InventoryResponse(
        UUID productId,
        int availableQuantity,
        int reservedQuantity
) {
    public static InventoryResponse fromEntity(Inventory inventory){
        return new InventoryResponse(
                inventory.getProductId(),
                inventory.getAvailableQuantity(),
                inventory.getReservedQuantity()
        );
    }
}
