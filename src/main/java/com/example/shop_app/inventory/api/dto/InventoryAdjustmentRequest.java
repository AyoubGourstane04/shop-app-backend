package com.example.shop_app.inventory.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InventoryAdjustmentRequest(
        @NotNull(message = "Adjustment quantity is required")
        Integer delta,

        @NotBlank(message = "Adjustment reason is required")
        @Size(max = 500)
        String reason
) {}
