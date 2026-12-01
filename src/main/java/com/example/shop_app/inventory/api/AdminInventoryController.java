package com.example.shop_app.inventory.api;

import com.example.shop_app.inventory.api.dto.InventoryAdjustmentRequest;
import com.example.shop_app.inventory.api.dto.InventoryResponse;
import com.example.shop_app.inventory.application.InventoryAdjustmentService;
import com.example.shop_app.users.domain.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/inventory")
@RequiredArgsConstructor
public class AdminInventoryController {
    private final InventoryAdjustmentService inventoryAdjustmentService;

    @PostMapping("/{productId}/adjust")
    public InventoryResponse adjustInventory(
            @PathVariable UUID productId,
            @RequestHeader("Idempotency-key") String idempotencyKey,
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody InventoryAdjustmentRequest request
    ){
        return inventoryAdjustmentService.adjustStock(productId, currentUser.getId(), idempotencyKey, request);

    }




}
