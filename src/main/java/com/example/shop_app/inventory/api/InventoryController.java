package com.example.shop_app.inventory.api;

import com.example.shop_app.inventory.api.dto.InventoryResponse;
import com.example.shop_app.inventory.application.InventoryService;
import com.example.shop_app.inventory.domain.Inventory;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
public class InventoryController {
    private final InventoryService inventoryService;

    @PostMapping("/{productId}/initialize")
    @ResponseStatus(HttpStatus.CREATED)
    public void initialize(@PathVariable UUID productId, @RequestParam int quantity){
        inventoryService.initialize(productId, quantity);
    }

    @GetMapping("/{productId}")
    @ResponseStatus(HttpStatus.OK)
    public InventoryResponse getStock(@PathVariable UUID productId){
        return InventoryResponse.fromEntity(inventoryService.getStock(productId));
    }

    @PostMapping("/batch-check")
    @ResponseStatus(HttpStatus.OK)
    public Map<UUID, Integer> batchCheckStock(@RequestBody List<UUID> productIds){
        return inventoryService.getStockBatch(productIds);
    }

}
