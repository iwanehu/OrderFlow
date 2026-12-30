package com.orderflow.orders.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
    Long productId,
    Integer quantity,
    BigDecimal unitPrice,
    BigDecimal lineTotal
) {
    
}
