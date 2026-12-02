package com.example.shop_app.order.api;

import com.example.shop_app.common.security.GuestCheckoutTokenService;
import com.example.shop_app.order.api.dto.CheckoutRequest;
import com.example.shop_app.order.api.dto.OrderDetailResponse;
import com.example.shop_app.order.api.dto.OrderResponse;
import com.example.shop_app.order.application.OrderManagementService;
import com.example.shop_app.order.application.OrderService;
import com.example.shop_app.order.domain.Order;
import com.example.shop_app.users.domain.User;
import jakarta.servlet.http.HttpServletResponse;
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
    private final GuestCheckoutTokenService guestCheckoutTokenService;
    private final OrderManagementService orderManagementService;

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody CheckoutRequest request,
            HttpServletResponse response
    ){

        UUID customerId = currentUser != null
                ? currentUser.getId()
                : null;

        OrderResponse order = orderService.processCheckout(idempotencyKey, customerId, request);

        if(currentUser == null){
            String guestToken = guestCheckoutTokenService.generateToken(order.id());

            response.setHeader(
                    "X-Guest-Checkout-Token",
                    guestToken
            );
        }

        response.setHeader("Cache-Control", "no-store");

        return order;
    }

    @GetMapping("/my-orders")
    public List<OrderResponse> getMyOrders(@AuthenticationPrincipal User currentUser){
        return orderService.getUserOrders(currentUser.getId());
    }

    @GetMapping("/{id}")
    public OrderDetailResponse getOrder(
            @PathVariable UUID id,
            @AuthenticationPrincipal User currentUser,
            @RequestHeader(
                    value = "X-Guest-Checkout-Token",
                    required = false
            )
            String guestToken
    ){
        UUID customerId = currentUser != null
                ? currentUser.getId()
                : null;

        return orderManagementService.getAuthorizedOrder(id, customerId,guestToken);
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancelOrder(
            @PathVariable UUID id,
            @AuthenticationPrincipal User currentUser,
            @RequestHeader(
                    value = "X-Guest-Checkout-Token",
                    required = false
            )
            String guestToken
    ){
        UUID customerId = currentUser != null
                ? currentUser.getId()
                : null;

        return orderManagementService.cancelOrder(id, customerId,guestToken);
    }




}
