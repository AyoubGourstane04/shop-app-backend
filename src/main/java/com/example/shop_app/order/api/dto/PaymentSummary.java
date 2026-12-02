package com.example.shop_app.order.api.dto;

import com.example.shop_app.payment.domain.Payment;
import com.example.shop_app.payment.domain.PaymentStatus;

public record PaymentSummary(
        PaymentStatus status,
        String method
) {
    public static PaymentSummary fromEntity(Payment payment){
        return new PaymentSummary(
                payment.getStatus(),
                payment.getPaymentMethod()
        );
    }
}
