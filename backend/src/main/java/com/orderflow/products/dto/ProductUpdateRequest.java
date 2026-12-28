package com.orderflow.products.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductUpdateRequest(

    @NotBlank
    @Size(max = 150)
    String name,

    String description,

    @NotNull
    @DecimalMin("0.0")
    BigDecimal price
) {
    
}
