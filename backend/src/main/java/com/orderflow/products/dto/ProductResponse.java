package com.orderflow.products.dto;

import java.time.LocalDateTime;

public record ProductResponse(
    Long id,
    String name,
    String description,
    String price,
    Integer stock,
    LocalDateTime createdAt
) {
    
}
