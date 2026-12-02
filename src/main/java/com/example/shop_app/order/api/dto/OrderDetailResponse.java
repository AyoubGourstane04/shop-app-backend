package com.example.shop_app.order.api.dto;

import com.example.shop_app.order.domain.Order;
import com.example.shop_app.order.domain.OrderStatus;
import com.example.shop_app.order.domain.ShippingAddress;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderDetailResponse(
        UUID id,
        String orderNumber,
        UUID customerId,
        OrderStatus status,
        BigDecimal totalAmount,
        String currency,
        List<OrderItemResponse> items,
        Instant createdAt,
        Instant expiresAt,
        boolean guest,
        CustomerSummary customer,
        ShippingAddress shipping,
        PaymentSummary payment
) {
    public static OrderDetailResponse fromEntity(Order order, CustomerSummary customer, PaymentSummary payment){
        OrderResponse response = OrderResponse.fromEntity(order);

        return new OrderDetailResponse(
                response.id(),
                response.orderNumber(),
                response.customerId(),
                response.status(),
                response.totalAmount(),
                response.currency(),
                response.items(),
                response.createdAt(),
                order.getExpiresAt(),
                order.isGuest(),
                customer,
                order.getShipping(),
                payment
        );


    }


}
