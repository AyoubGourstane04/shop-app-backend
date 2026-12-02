package com.example.shop_app.order.application;

import com.example.shop_app.common.security.GuestCheckoutTokenService;
import com.example.shop_app.order.domain.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderAccessService {
    private final GuestCheckoutTokenService guestCheckoutTokenService;

    public void verifyOrderOwnership(Order order, UUID customerId, String guestToken){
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
