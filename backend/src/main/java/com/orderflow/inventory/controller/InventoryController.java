package com.orderflow.inventory.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.orderflow.inventory.dto.InventoryMovementRequest;
import com.orderflow.inventory.dto.InventoryMovementResponse;
import com.orderflow.inventory.service.InventoryService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/products/{productId}/inventory")
public class InventoryController {
    
    private final InventoryService service;

    public InventoryController(InventoryService service){
        this.service= service;
    }


    @PostMapping("/movements")
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryMovementResponse adjustStock(
        @PathVariable Long productId,
        @Valid @RequestBody InventoryMovementRequest request
    ){
        return service.adjustStock(productId, request);
    }


    @GetMapping("/movements")
    public List<InventoryMovementResponse> history(
        @PathVariable Long productId
    ){
        return service.history(productId);
    }

}
