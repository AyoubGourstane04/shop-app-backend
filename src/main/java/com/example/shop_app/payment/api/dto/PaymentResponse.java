package com.example.shop_app.payment.api.dto;

import com.example.shop_app.payment.domain.Payment;
import com.example.shop_app.payment.domain.PaymentStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        UUID orderId,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        String paymentMethod,
        String externalTransactionId
) {
    public static PaymentResponse fromEntity(Payment payment){
        return new PaymentResponse(
                payment.getId(),
                payment.getOrderId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus(),
                payment.getPaymentMethod(),
                payment.getExternalTransactionId()
        );
    }


}
