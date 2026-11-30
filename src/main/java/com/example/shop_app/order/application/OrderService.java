package com.example.shop_app.order.application;

import com.example.shop_app.catalog.domain.ProductStatus;
import com.example.shop_app.inventory.application.InventoryService;
import com.example.shop_app.catalog.api.dto.ProductResponse;
import com.example.shop_app.catalog.application.ProductService;
import com.example.shop_app.common.metrics.MetricService;
import com.example.shop_app.common.outbox.OutboxEvent;
import com.example.shop_app.common.outbox.OutboxRepository;
import com.example.shop_app.order.api.dto.CheckoutRequest;
import com.example.shop_app.order.api.dto.OrderItemRequest;
import com.example.shop_app.order.api.dto.OrderResponse;
import com.example.shop_app.order.domain.Order;
import com.example.shop_app.order.domain.OrderCreatedEvent;
import com.example.shop_app.order.domain.OrderItem;
import com.example.shop_app.order.domain.ShippingAddress;
import com.example.shop_app.order.infrastructure.OrderRepository;
import com.example.shop_app.users.domain.User;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orderRepository;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final MetricService metricService;
    @Value("${shop.order.reservation-duration:15m}")
    private Duration reservationDuration;

    @Transactional
    public OrderResponse processCheckout(String idempotencyKey, UUID customerId, CheckoutRequest request){
        if(idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 128){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid checkout key"
            );
        }

        if(customerId == null){
            try{
                UUID key = UUID.fromString(idempotencyKey);

                if(key.version() != 4 || key.variant() != 2 || !key.toString().equalsIgnoreCase(idempotencyKey)){
                    throw new IllegalArgumentException();
                }
            }catch (IllegalArgumentException exception){
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Guest checkout requires a UUID v4 idempotency key"
                );
            }
        }

        var shipping = request.shipping();

        var address = new ShippingAddress(
                shipping.firstName(),
                shipping.lastName(),
                shipping.email(),
                shipping.phone(),
                shipping.address(),
                shipping.city(),
                shipping.postalCode(),
                shipping.country()
        );

        var existing = orderRepository.findByCheckoutKey(idempotencyKey);

        if(existing.isPresent()){
            Order saved = existing.get();
            boolean guestCheckout = customerId == null;

            boolean sameCustomer = guestCheckout
                    ? saved.isGuest()
                    : !saved.isGuest()
                            && customerId.equals(saved.getCustomerId());

            if(!sameCustomer){
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Checkout key already used"
                );
            }


            var savedItems = saved.getItems().stream()
                    .map(item -> new OrderItemRequest(
                            item.getProductId(),
                            item.getQuantity()
                    ))
                    .toList();
            if(!saved.getCurrency().equals(request.currency())
                || !address.equals(saved.getShipping())
                || !sameItems(savedItems, request.items())){

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Checkout key already used with a different request"
                );
            }
            return OrderResponse.fromEntity(saved);
        }

        boolean guestCheckout = customerId == null;

        UUID resolvedCustomerId = guestCheckout
                ? UUID.randomUUID()
                : customerId;

        Order order = new Order(resolvedCustomerId, request.currency());

        order.setGuest(guestCheckout);
        order.setShipping(address);
        order.setCheckoutKey(idempotencyKey);
        order.setExpiresAt(
                Instant.now().plus(reservationDuration)
        );

        try {
            order = orderRepository.saveAndFlush(order);
        }catch (DataIntegrityViolationException ex) {
            if(ex.getCause() instanceof ConstraintViolationException violation && "uq_orders_checkout_key".equals(violation.getConstraintName())){
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Checkout already submitted",
                        ex
                );
            }
            throw ex;
        }

        var sortedItems = request.items().stream()
                .sorted(Comparator.comparing(OrderItemRequest::productId))
                .toList();


        for(OrderItemRequest req : sortedItems){
            ProductResponse product = productService.getProductForCheckout(req.productId());

            if(product.status() != ProductStatus.PUBLISHED || !product.currency().equals(request.currency())){
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Product is unavailable in this order currency"
                );
            }

            inventoryService.reserveStock(product.id(), req.quantity());

            OrderItem item = new OrderItem(product.id(), product.name(), product.price(), req.quantity());
            order.addItem(item);
        }

        Order saved = orderRepository.save(order);

        OrderCreatedEvent event = new OrderCreatedEvent(
                saved.getId(),
                saved.getOrderNumber(),
                saved.getCustomerId(),
                saved.getTotalAmount(),
                saved.getCurrency(),
                saved.getCreatedAt()
        );

        try {
            String payload = objectMapper.writeValueAsString(event);

            OutboxEvent outboxEvent = new OutboxEvent(
                    "ORDER",
                    saved.getId(),
                    "Order Created",
                    payload
            );
            outboxRepository.save(outboxEvent);
            log.info("Persisted OutboxEvent for Order {}", saved.getOrderNumber());
        }catch (JsonProcessingException ex){
            throw new RuntimeException("Failed to serialize order event", ex);
        }

        OrderResponse response = OrderResponse.fromEntity(saved);
        metricService.incrementOrdersCreated();

        return response;

    }

    private boolean sameItems(List<OrderItemRequest> first,  List<OrderItemRequest> second) {
        var comparator = Comparator.comparing(OrderItemRequest::productId)
                .thenComparingInt(OrderItemRequest::quantity);

        return first.stream()
                .sorted(comparator)
                .toList()
                .equals(
                        second.stream()
                                .sorted(comparator)
                                .toList()
                );
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getUserOrders(UUID userId) {
        return orderRepository.findByCustomerIdAndGuestFalseOrderByCreatedAtDesc(userId).stream()
                .map(OrderResponse::fromEntity)
                .toList();
    }
}
