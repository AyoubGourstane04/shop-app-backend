package com.example.shop_app.order.api.dto;

import com.example.shop_app.order.domain.Order;
import com.example.shop_app.order.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminOrderResponse(
        UUID id,
        String orderNumber,
        UUID customerId,
        OrderStatus status,
        BigDecimal totalAmount,
        String currency,
        List<OrderItemResponse> items,
        Instant createdAt,
        boolean guest,
        CustomerSummary customer
) {
    public static AdminOrderResponse fromEntity(Order order, CustomerSummary customer){
        OrderResponse response = OrderResponse.fromEntity(new Order());
        return new AdminOrderResponse(
                response.id(),
                response.orderNumber(),
                response.customerId(),
                response.status(),
                response.totalAmount(),
                response.currency(),
                response.items(),
                response.createdAt(),
                order.isGuest(),
                customer
        );
    }

}
