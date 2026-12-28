package com.orderflow.inventory.dto;

import java.time.Instant;

public record InventoryMovementResponse(
    Long id,
    Long productId,
    Integer quantityChange,
    Integer stockAfter,
    String reason,
    Instant createdAt
) {
    
}
