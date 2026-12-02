package com.example.shop_app.order.api.dto;

import java.util.UUID;

public record CustomerSummary(
        UUID id,
        String name
) {}
