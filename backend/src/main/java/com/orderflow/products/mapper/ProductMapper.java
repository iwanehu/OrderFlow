package com.orderflow.products.mapper;

import org.springframework.stereotype.Component;

import com.orderflow.products.dto.ProductResponse;
import com.orderflow.products.entity.Product;

@Component
public class ProductMapper {


    public ProductResponse toResponse(Product product){

        return new ProductResponse(
            product.getId(),
            product.getName(),
            product.getDescription(),
            product.getPrice().toString(),
            product.getStock(),
            product.getCreatedAt()
        );
    }
    
}
