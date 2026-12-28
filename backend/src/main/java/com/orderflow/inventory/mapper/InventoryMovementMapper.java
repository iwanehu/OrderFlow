package com.orderflow.inventory.mapper;

import com.orderflow.inventory.entity.InventoryMovement;

import org.springframework.stereotype.Component;

import com.orderflow.inventory.dto.InventoryMovementResponse;
@Component
public class InventoryMovementMapper {
    

    public InventoryMovementResponse toResponse(InventoryMovement movement){
        return new InventoryMovementResponse(
            movement.getId(),
            movement.getProductId(),
            movement.getQuantityChange(),
            movement.getStockAfter(),
            movement.getReason(),
            movement.getCreatedAt()
        );
    }
}
