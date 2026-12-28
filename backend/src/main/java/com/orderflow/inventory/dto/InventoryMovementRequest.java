package com.orderflow.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InventoryMovementRequest(
    @NotNull
    Integer quantityChange,

    @NotBlank
    @Size(max = 255)
    String reason
) {
    
}
