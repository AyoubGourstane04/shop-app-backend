package com.example.shop_app.payment.application;


import com.example.shop_app.order.domain.Order;
import com.example.shop_app.order.infrastructure.OrderRepository;
import com.example.shop_app.payment.api.dto.PaymentListResponse;
import com.example.shop_app.payment.domain.Payment;
import com.example.shop_app.payment.infrastructure.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaymentManagementService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public Page<PaymentListResponse> getPayments(Pageable pageable){
        Page<Payment> payments = paymentRepository.findAll(pageable);

        if(payments.isEmpty()){
            return payments.map(payment -> PaymentListResponse.fromEntity(payment, null));
        }

        var orderIds = payments.getContent()
                .stream()
                .map(Payment::getOrderId)
                .distinct()
                .toList();

        Map<UUID, String> orderNumbers = orderRepository.findOrderNumbersByIds(orderIds)
                .stream()
                .collect(Collectors.toMap(
                        OrderRepository.OrderNumberProjection::getId,
                        OrderRepository.OrderNumberProjection::getOrderNumber
                ));

        return payments.map(payment -> PaymentListResponse.fromEntity(payment, orderNumbers.get(payment.getOrderId())));
    }

    @Transactional(readOnly = true)
    public PaymentListResponse getPayment(UUID id){
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment not found"
                ));

        String orderNumber = orderRepository.findById(payment.getOrderId())
                .map(Order::getOrderNumber)
                .orElse(null);


        return PaymentListResponse.fromEntity(
                payment,
                orderNumber
        );
    }



}
