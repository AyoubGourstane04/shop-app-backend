package com.example.shop_app.payment.api;

import com.example.shop_app.payment.api.dto.PaymentListResponse;
import com.example.shop_app.payment.application.PaymentManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/payments")
@RequiredArgsConstructor
public class AdminPaymentController {
    private final PaymentManagementService paymentManagementService;

    @GetMapping
    public Page<PaymentListResponse> getPayments(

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

        return paymentManagementService.getPayments(pageable);
    }

    @GetMapping("/{id}")
    public PaymentListResponse getPayment(@PathVariable UUID id){
        return paymentManagementService.getPayment(id);
    }



}
