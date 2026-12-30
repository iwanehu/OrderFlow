
package com.orderflow.orders.service;

import com.orderflow.inventory.dto.InventoryMovementRequest;
import com.orderflow.inventory.service.InventoryService;
import com.orderflow.orders.dto.CreateOrderRequest;
import com.orderflow.orders.dto.OrderItemRequest;
import com.orderflow.orders.dto.OrderResponse;
import com.orderflow.orders.entity.Order;
import com.orderflow.orders.entity.OrderItem;
import com.orderflow.orders.mapper.OrderMapper;
import com.orderflow.orders.repository.OrderRepository;
import com.orderflow.products.entity.Product;
import com.orderflow.products.repository.ProductRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final InventoryService inventoryService;
    private final OrderMapper mapper;

    public OrderService(
            OrderRepository orderRepository,
            ProductRepository productRepository,
            InventoryService inventoryService,
            OrderMapper mapper
    ) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.inventoryService = inventoryService;
        this.mapper = mapper;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {

        // 1. Validar la petición
        if (request == null
                || request.items() == null
                || request.items().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Order must contain at least one item"
            );
        }

        Set<Long> uniqueProducts = new HashSet<>();

        for (OrderItemRequest item : request.items()) {

            if (item == null
                    || item.productId() == null
                    || item.quantity() == null
                    || item.quantity() <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid order item"
                );
            }

            if (!uniqueProducts.add(item.productId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate product in order"
                );
            }
        }

        // 2. Bloquear productos en orden fijo
        // para reducir el riesgo de deadlocks.
        List<Long> productIds = uniqueProducts.stream()
                .sorted()
                .toList();

        Map<Long, Product> products = new HashMap<>();

        for (Long productId : productIds) {
            Product product = productRepository
                    .findByIdForUpdate(productId)
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Product not found: " + productId
                            )
                    );

            products.put(productId, product);
        }

        // 3. Comprobar existencias antes de guardar
        for (OrderItemRequest item : request.items()) {

            Product product = products.get(item.productId());

            if (product.getStock() < item.quantity()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Insufficient stock for product: "
                                + item.productId()
                );
            }
        }

        // 4. Crear el pedido y calcular su total
        Order order = new Order();

        for (OrderItemRequest item : request.items()) {

            Product product = products.get(item.productId());

            order.addItem(new OrderItem(
                    product.getId(),
                    item.quantity(),
                    product.getPrice()
            ));
        }

        Order savedOrder = orderRepository.saveAndFlush(order);

        // 5. Descontar stock y registrar movimientos
        // Se ejecutan dentro de la misma transacción.
        for (Long productId : productIds) {

            OrderItemRequest item = request.items().stream()
                    .filter(i -> i.productId().equals(productId))
                    .findFirst()
                    .orElseThrow();

            inventoryService.adjustStock(
                    productId,
                    new InventoryMovementRequest(
                            -item.quantity(),
                            "ORDER:" + savedOrder.getId()
                    )
            );
        }

        return mapper.toResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(Long id) {

        Order order = orderRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Order not found: " + id
                        )
                );

        return mapper.toResponse(order);
    }
}
