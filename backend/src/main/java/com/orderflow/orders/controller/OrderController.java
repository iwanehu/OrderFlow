
package com.orderflow.orders.controller;

import com.orderflow.orders.dto.CreateOrderRequest;
import com.orderflow.orders.dto.OrderResponse;
import com.orderflow.orders.service.OrderService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(
            @Valid @RequestBody CreateOrderRequest request
    ) {
        OrderResponse response = service.create(request);

        return ResponseEntity
                .created(URI.create(
                        "/api/orders/" + response.id()
                ))
                .body(response);
    }

    @GetMapping("/{id}")
    public OrderResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }
}
