package com.example.shop_app.inventory.application;

import com.example.shop_app.inventory.api.dto.InventoryAdjustmentRequest;
import com.example.shop_app.inventory.api.dto.InventoryResponse;
import com.example.shop_app.inventory.domain.Inventory;
import com.example.shop_app.inventory.domain.InventoryAdjustment;
import com.example.shop_app.inventory.infrastructure.InventoryAdjustmentRepository;
import com.example.shop_app.inventory.infrastructure.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryAdjustmentService {
    private final InventoryAdjustmentRepository inventoryAdjustmentRepository;
    private final InventoryRepository inventoryRepository;

    @Transactional
    public InventoryResponse adjustStock(
            UUID productId,
            UUID adminId,
            String idempotencyKey,
            InventoryAdjustmentRequest request
    ){
        validateRequest(idempotencyKey,request);

        String reason = request.reason().trim();

        Inventory inventory = inventoryRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Inventory not found"
                ));

        var existing = inventoryAdjustmentRepository.findByIdempotencyKey(idempotencyKey);

        if(existing.isPresent()){
            InventoryAdjustment adjustment = existing.get();

            if(!adjustment.getAdminId().equals(adminId)
                    || !adjustment.getProductId().equals(productId)
                    || adjustment.getDelta() != request.delta()
                    || !adjustment.getReason().equals(reason)){

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key already used"
                );
            }

            return new InventoryResponse(
                    adjustment.getProductId(),
                    adjustment.getAvailableAfter(),
                    adjustment.getReservedAfter()
            );
        }

        long newAvailable = (long) inventory.getAvailableQuantity() + request.delta();

        if(newAvailable < 0 || newAvailable + inventory.getReservedQuantity() > Integer.MAX_VALUE){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Adjustment would result in invalid stock"
            );
        }

        inventory.setAvailableQuantity((int) newAvailable);

        InventoryAdjustment adjustment = new InventoryAdjustment(
                productId,
                adminId,
                idempotencyKey,
                request.delta(),
                reason,
                inventory.getAvailableQuantity(),
                inventory.getReservedQuantity()
        );

        try {
            inventoryAdjustmentRepository.saveAndFlush(adjustment);

        } catch (DataIntegrityViolationException ex) {

            if (ex.getCause() instanceof
                    ConstraintViolationException violation
                    && "uq_inventory_adjustment_key".equals(
                    violation.getConstraintName()
            )) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Concurrent adjustment conflict"
                );
            }

            throw ex;
        }

        log.info(
                "Inventory adjusted for product {} by admin {}: delta={}",
                productId,
                adminId,
                request.delta()
        );

        return InventoryResponse.fromEntity(inventory);
    }


    private void validateRequest(String idempotencyKey, InventoryAdjustmentRequest request) {
        if(idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 128){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid idempotency key"
            );
        }

        if(request.delta() == null || request.delta() == 0){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Adjustment delta must be nonzero"
            );
        }
    }


}
