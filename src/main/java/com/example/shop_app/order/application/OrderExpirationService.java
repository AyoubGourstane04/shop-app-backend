package com.example.shop_app.order.application;

import com.example.shop_app.inventory.application.InventoryService;
import com.example.shop_app.order.domain.Order;
import com.example.shop_app.order.domain.OrderItem;
import com.example.shop_app.order.domain.OrderStatus;
import com.example.shop_app.order.infrastructure.OrderRepository;
import com.example.shop_app.payment.infrastructure.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderExpirationService {
    private final OrderRepository orderRepository;
    private final InventoryService inventoryService;
    private final PaymentRepository paymentRepository;

    @Transactional
    public boolean expireOrder(UUID orderId){
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElse(null);

        if(order == null){
            return false;
        }

        if(order.getStatus() != OrderStatus.PENDING){
            return false;
        }

        if(order.getExpiresAt() == null || order.getExpiresAt().isAfter(Instant.now())){
            return false;
        }

        if(paymentRepository.findByOrderId(orderId).isPresent()){
            log.warn(
                    "Skipping expiration for order {}: payment record exists",
                    order.getOrderNumber()
            );

            return false;
        }

        var sortedItems = order.getItems()
                .stream()
                .sorted(Comparator.comparing(OrderItem::getProductId))
                .toList();

        for(OrderItem item : sortedItems){
            inventoryService.releaseStock(
                    item.getProductId(),
                    item.getQuantity()
            );
        }

        order.setStatus(OrderStatus.CANCELLED);
        log.info(
                "Order {} expired. Reserved stock released.",
                order.getOrderNumber()
        );

        return true;
    }








}
