package com.orderflow.inventory.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.orderflow.inventory.dto.InventoryMovementRequest;
import com.orderflow.inventory.dto.InventoryMovementResponse;
import com.orderflow.inventory.entity.InventoryMovement;
import com.orderflow.inventory.mapper.InventoryMovementMapper;
import com.orderflow.inventory.repository.InventoryMovementRepository;
import com.orderflow.products.entity.Product;
import com.orderflow.products.repository.ProductRepository;

@Service
public class InventoryService {

    private final ProductRepository productRepository;
    private final InventoryMovementRepository movementRepository;
    private final InventoryMovementMapper mapper;
    
    public InventoryService(ProductRepository productRepository,
        InventoryMovementRepository movementRepository,InventoryMovementMapper mapper
    ){
        this.productRepository= productRepository;
        this.movementRepository= movementRepository;
        this.mapper= mapper;

    }

    @Transactional
    public InventoryMovementResponse adjustStock(
        Long productId, InventoryMovementRequest request
    ){

        int change= request.quantityChange();

        if(change==0){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Quantity change cannot be zero");
        }

      Product product = productRepository
                .findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found: " + productId
                ));

           int newStock;
           
           try{
                newStock= Math.addExact(product.getStock(), change);
           }catch(ArithmeticException ex){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Stock quantity overflow");
           }

           if (newStock < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Insufficient stock");
           }

           product.setStock(newStock);


           InventoryMovement movement = new InventoryMovement(productId, change, newStock, request.reason().trim());

           movement = movementRepository.save(movement);

           return mapper.toResponse(movement);

    }

    @Transactional(readOnly = true)
    public List<InventoryMovementResponse> history(Long productId){
        if(!productRepository.existsById(productId)){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found: "+ productId);
        }

        return movementRepository.findByProductIdOrderByCreatedAtDescIdDesc(productId)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }
}
