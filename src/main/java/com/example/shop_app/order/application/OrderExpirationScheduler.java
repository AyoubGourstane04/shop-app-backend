package com.example.shop_app.order.application;

import com.example.shop_app.order.domain.OrderStatus;
import com.example.shop_app.order.infrastructure.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpirationScheduler {
    private final OrderRepository orderRepository;
    private final OrderExpirationService expirationService;
    private static final int BATCH_SIZE = 100;

    @Scheduled(
            fixedDelayString = "${shop.order.expiration-check-interval:30000}"
    )
    public void expiredPendingOrders(){
        var expiredOrderIds = orderRepository.findExpiredOrderIds(
                OrderStatus.PENDING,
                Instant.now(),
                PageRequest.of(0, BATCH_SIZE)
        );

        int expiredCount = 0;

        for(UUID orderId : expiredOrderIds){
            try{
                if(expirationService.expireOrder(orderId)){
                    expiredCount++;
                }
            }catch (Exception ex){
                log.error(
                        "Failed to expire order {}",
                        orderId,
                        ex
                );
            }
        }

        if(expiredCount > 0){
            log.info(
                    "Expired {} abandoned orders",
                    expiredCount
            );
        }
    }
}
