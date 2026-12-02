package com.example.shop_app.order.application;

import com.example.shop_app.inventory.application.InventoryService;
import com.example.shop_app.order.api.dto.*;
import com.example.shop_app.order.domain.Order;
import com.example.shop_app.order.domain.OrderItem;
import com.example.shop_app.order.domain.OrderStatus;
import com.example.shop_app.order.infrastructure.OrderRepository;
import com.example.shop_app.order.infrastructure.OrderSpecification;
import com.example.shop_app.payment.infrastructure.PaymentRepository;
import com.example.shop_app.users.domain.User;
import com.example.shop_app.users.infrastructure.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
public class OrderManagementService {
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final InventoryService inventoryService;
    private final OrderAccessService orderAccessService;

    @Transactional(readOnly = true)
    public Page<AdminOrderResponse> getAdminOrders(
            String query,
            OrderStatus status,
            Pageable pageable
    ){
        Page<Order> page = orderRepository.findAll(OrderSpecification.filterBy(query, status), pageable);

        if(page.isEmpty()){
            return page.map(order -> AdminOrderResponse.fromEntity(order, null));
        }

        var orderIds = page.getContent().stream()
                .map(Order::getId)
                .toList();

        Map<UUID, Order> ordersWithItems = orderRepository.findAllWithItemsById(orderIds)
                .stream()
                .collect(Collectors.toMap(Order::getId, Function.identity()));

        var customerIds = page.getContent()
                .stream()
                .filter(order -> !order.isGuest())
                .map(Order::getCustomerId)
                .distinct()
                .toList();

        Map<UUID, User> customers = userRepository.findAllById(customerIds)
                .stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        return page.map(order -> {
            Order completeOrder = ordersWithItems.get(order.getId());

            User customer = order.isGuest() ? null : customers.get(order.getCustomerId());

            return AdminOrderResponse.fromEntity(
                    completeOrder,
                    toCustomerSummary(customer)
            );
        });
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getAdminOrder(UUID orderId){
        Order order = findOrderOrThrow(orderId);

        return buildOrderDetails(order);
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getAuthorizedOrder(UUID orderId, UUID customerId, String guestToken){
        Order order = findOrderOrThrow(orderId);

        orderAccessService.verifyOrderOwnership(order, customerId, guestToken);

        return buildOrderDetails(order);
    }

    @Transactional
    public OrderResponse cancelOrder(UUID orderId, UUID customerId, String guestToken){
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));

        orderAccessService.verifyOrderOwnership(order, customerId, guestToken);

        if(order.getStatus() == OrderStatus.CANCELLED){
            return OrderResponse.fromEntity(order);
        }

        if(order.getStatus() != OrderStatus.PENDING){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending orders can be cancelled"
            );
        }

        if(!paymentRepository.findByOrderId(orderId).isPresent()){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order has an existing payment record"
            );
        }

        var sortedItems = order.getItems()
                .stream()
                .sorted(Comparator.comparing(OrderItem::getProductId))
                .toList();

        for(OrderItem item : sortedItems){
            inventoryService.releaseStock(item.getProductId(), item.getQuantity());
        }

        order.setStatus(OrderStatus.CANCELLED);

        return OrderResponse.fromEntity(order);
    }


    private CustomerSummary toCustomerSummary(User user) {

        if(user == null){
            return null;
        }

        return new CustomerSummary(user.getId(),  user.getFirstName() + " " + user.getLastName());
    }


    private Order findOrderOrThrow(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));
    }


    private OrderDetailResponse buildOrderDetails(Order order) {
        CustomerSummary customerSummary = order.isGuest()
                ? null
                : userRepository.findById(order.getCustomerId())
                    .map(this::toCustomerSummary)
                    .orElse(null);

        PaymentSummary payment = paymentRepository.findByOrderId(order.getId())
                .map(PaymentSummary::fromEntity)
                .orElse(null);

        return OrderDetailResponse.fromEntity(order, customerSummary, payment);
    }
}
