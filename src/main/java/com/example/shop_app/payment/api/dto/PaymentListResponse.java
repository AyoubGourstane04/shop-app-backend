package com.example.shop_app.payment.api.dto;

import com.example.shop_app.payment.domain.Payment;
import com.example.shop_app.payment.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentListResponse(
        UUID id,
        UUID orderId,
        String orderNumber,
        BigDecimal amount,
        String currency,
        String method,
        PaymentStatus status,
        Instant createdAt,
        String externalTransactionId
) {
    public static PaymentListResponse fromEntity(Payment payment, String orderNumber){
        return new PaymentListResponse(
                payment.getId(),
                payment.getOrderId(),
                orderNumber,
                payment.getAmount(),
                payment.getCurrency(),
                payment.getPaymentMethod(),
                payment.getStatus(),
                payment.getCreatedAt(),
                payment.getExternalTransactionId()
        );
    }
}
