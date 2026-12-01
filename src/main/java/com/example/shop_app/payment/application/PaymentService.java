package com.example.shop_app.payment.application;

import com.example.shop_app.common.security.GuestCheckoutTokenService;
import com.example.shop_app.inventory.application.InventoryService;
import com.example.shop_app.common.metrics.MetricService;
import com.example.shop_app.order.domain.Order;
import com.example.shop_app.order.domain.OrderItem;
import com.example.shop_app.order.domain.OrderStatus;
import com.example.shop_app.order.infrastructure.OrderRepository;
import com.example.shop_app.payment.domain.Payment;
import com.example.shop_app.payment.domain.PaymentStatus;
import com.example.shop_app.payment.infrastructure.ExternalPaymentGatewayClient;
import com.example.shop_app.payment.infrastructure.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Comparator;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final InventoryService inventoryService;
    private final ExternalPaymentGatewayClient gatewayClient;
    private final MetricService metricService;
    private final GuestCheckoutTokenService guestCheckoutTokenService;
    private static final Set<String> SUPPORTED_PAYMENT_METHODS = Set.of("CARD", "FAIL_CARD", "TIMEOUT");

    @Transactional
    public Payment processPayment(UUID orderId, String idempotencyKey, String paymentMethod, UUID customerId, String guestToken){
        if(idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 128){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment key"
            );
        }

        if(paymentMethod == null || !SUPPORTED_PAYMENT_METHODS.contains(paymentMethod)){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment method is required"
            );
        }

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));

        verifyOrderOwnership(order, customerId, guestToken);


        var existing = paymentRepository.findByIdempotencyKey(idempotencyKey);

        if(existing.isPresent()){
            Payment saved = existing.get();

            if(!orderId.equals(saved.getOrderId()) || !Objects.equals(paymentMethod, saved.getPaymentMethod())){
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Payment key already used"
                );
            }

            return saved;
        }

        if(order.getStatus() != OrderStatus.PENDING){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order is no longer awaiting payment"
            );
        }

        if (order.getExpiresAt() == null
                || !order.getExpiresAt().isAfter(Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order reservation has expired"
            );
        }


        Payment payment;


        try {
            payment = paymentRepository.saveAndFlush(
                new Payment(
                    order.getId(),
                    idempotencyKey,
                    order.getTotalAmount(),
                    order.getCurrency(),
                    paymentMethod
            ));
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException violation) {
                String constraintName = violation.getConstraintName();
                if ("payments_idempotency_key_key".equals(constraintName)
                        || "payments_order_id_key".equals(constraintName)) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Payment already submitted or idempotency key already used",
                            ex
                    );
                }
            }

            throw ex;
        }

        ExternalPaymentGatewayClient.GatewayResponse response = gatewayClient.charge(
                payment.getAmount(),
                payment.getCurrency(),
                payment.getPaymentMethod()
        );

        if(response.successful()){
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setExternalTransactionId(response.transactionId());
            order.setStatus(OrderStatus.PAID);

            var sortedItem = order.getItems().stream()
                    .sorted(Comparator.comparing(OrderItem::getProductId))
                    .toList();

            for(OrderItem item : sortedItem){
                inventoryService.commitStock(item.getProductId(), item.getQuantity());
            }

            log.info("Saga Complete: Order {} is fully PAID and stock committed.", order.getOrderNumber());
        }else{
            executeSagaCompensation(order, payment, response.errorMessage());
        }

        paymentRepository.save(payment);
        orderRepository.save(order);

        return payment;
    }

    // SAGA COMPENSATING TRANSACTION: Undoes the inventory reservation and marks order as CANCELLED.
    private void executeSagaCompensation(Order order, Payment payment, String reason) {
        log.warn("Saga Compensation Triggered for Order {}. Reason: {}", order.getOrderNumber(), reason);
        payment.setStatus(PaymentStatus.FAILED);
        order.setStatus(OrderStatus.CANCELLED);

        var sortedItem = order.getItems().stream()
                .sorted(Comparator.comparing(OrderItem::getProductId))
                .toList();

        for(OrderItem item : sortedItem){
            inventoryService.releaseStock(item.getProductId(), item.getQuantity());
        }
        metricService.incrementPaymentsFailed();

        log.info("Saga Compensation Complete: Released stock back to inventory for Order {}.", order.getOrderNumber());
    }

    private void verifyOrderOwnership(Order order, UUID customerId, String guestToken){
        boolean authorized;

        if(order.isGuest()){
            authorized = customerId == null && guestCheckoutTokenService.isTokenValid(guestToken, order.getId());
        }else{
            authorized = customerId != null && customerId.equals(order.getCustomerId());
        }

        if(!authorized){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,  "Order not found");
        }
    }
}
