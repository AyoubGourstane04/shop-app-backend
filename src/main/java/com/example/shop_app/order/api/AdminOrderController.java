package com.example.shop_app.order.api;

import com.example.shop_app.order.api.dto.AdminOrderResponse;
import com.example.shop_app.order.api.dto.OrderDetailResponse;
import com.example.shop_app.order.application.OrderManagementService;
import com.example.shop_app.order.domain.OrderStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderManagementService orderManagementService;

    @GetMapping
    public Page<AdminOrderResponse> getOrders(
            @RequestParam(required = false)
            String query,

            @RequestParam(required = false)
            OrderStatus status,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size
    ){

        if(page < 0 || size < 1 || size > 100){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters"
            );
        }

        var pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
                        .and(Sort.by(Sort.Direction.DESC, "id"))
        );

        return orderManagementService.getAdminOrders(query, status, pageable);
    }

    @GetMapping("/{id}/cancel")
    public OrderDetailResponse getOrder(@PathVariable UUID id){
        return orderManagementService.getAdminOrder(id);
    }



}
