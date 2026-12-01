package com.example.shop_app.catalog.api.dto;

import com.example.shop_app.catalog.domain.ProductStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateProductStatusRequest(
        @NotNull(message = "Product status is required")
        ProductStatus status
) {}
