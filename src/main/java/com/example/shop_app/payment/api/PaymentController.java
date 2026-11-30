package com.example.shop_app.payment.api;

import com.example.shop_app.payment.api.dto.PaymentResponse;
import com.example.shop_app.payment.application.PaymentService;
import com.example.shop_app.payment.domain.Payment;
import com.example.shop_app.users.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService paymentService;

    public record PayOrderRequest(String paymentMethod){}

    @PostMapping("/{orderId}")
    public PaymentResponse payOrder(
            @PathVariable UUID orderId,
            @RequestHeader("Idempotency-Key") String idempotencyKey,

            @RequestHeader(
                    value = "X-Guest-Checkout-Token",
                    required = false
            )
            String guestToken,

            @AuthenticationPrincipal User currentUser,
            @RequestBody PayOrderRequest request

    ){

        UUID customerId = currentUser != null
                ? currentUser.getId()
                : null;


        return PaymentResponse.fromEntity(paymentService.processPayment(orderId, idempotencyKey, request.paymentMethod(), customerId, guestToken));
    }



}
