package com.example.shop_app.order.api;

import com.example.shop_app.order.api.dto.CheckoutRequest;
import com.example.shop_app.order.api.dto.OrderResponse;
import com.example.shop_app.order.application.OrderService;
import com.example.shop_app.order.domain.Order;
import com.example.shop_app.users.domain.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody CheckoutRequest request
    ){

        UUID customerId = currentUser != null
                ? currentUser.getId()
                : null;


        return orderService.processCheckout(idempotencyKey, customerId,request);
    }

    @GetMapping("/my-orders")
    public List<OrderResponse> getMyOrders(@AuthenticationPrincipal User currentUser){
        return orderService.getUserOrders(currentUser.getId());
    }

}
