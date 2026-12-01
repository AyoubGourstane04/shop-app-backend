package com.example.shop_app.catalog.api.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreateProductRequest(
        @NotBlank(message = "SKU is required")
        String sku,

        @NotBlank(message = "Name is required")
        String name,

        String description,

        @NotNull(message = "Price is required")
        @PositiveOrZero
        @Digits(integer = 10, fraction = 2)
        BigDecimal price,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "[A-Z]{3}")
        String currency,

        String imageUrl,

        @Size(max = 64)
        String categoryId,

        @NotNull(message = "Featured status is required")
        Boolean isFeatured
) {}
