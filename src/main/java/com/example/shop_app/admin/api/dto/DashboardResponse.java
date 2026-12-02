package com.example.shop_app.admin.api.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardResponse(
        ProductStatistics products,
        InventoryStatistics inventory,
        OrderStatistics orders,
        List<RevenueStatistics> paidRevenue
){
    public record ProductStatistics(
        long total,
        long published,
        long draft,
        long archived
    ){}

    public record InventoryStatistics(
            long lowStock,
            long soldOut
    ){}

    public record OrderStatistics(
            long pending,
            long confirmed,
            long paid,
            long cancelled
    ){}

    public record RevenueStatistics(
            String currency,
            BigDecimal amount
    ){}
}
