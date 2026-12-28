
package com.orderflow.inventory.service;

import com.orderflow.inventory.dto.InventoryMovementRequest;
import com.orderflow.inventory.dto.InventoryMovementResponse;
import com.orderflow.inventory.repository.InventoryMovementRepository;
import com.orderflow.products.entity.Product;
import com.orderflow.products.repository.ProductRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.util.concurrent.*;
import java.util.List;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class InventoryServiceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private InventoryMovementRepository movementRepository;

    private Product createProduct(int stock) {
        Product product = new Product(
                "Teclado de prueba",
                "Producto para pruebas de inventario",
                new BigDecimal("79.99"),
                stock
        );

        return productRepository.saveAndFlush(product);
    }

    @Test
    void shouldIncreaseStock() {
        Product product = createProduct(5);

        InventoryMovementResponse response =
                inventoryService.adjustStock(
                        product.getId(),
                        new InventoryMovementRequest(
                                10,
                                "Recepción de mercancía"
                        )
                );

        assertEquals(15, response.stockAfter());
        assertEquals(10, response.quantityChange());

        Product updated = productRepository
                .findById(product.getId())
                .orElseThrow();

        assertEquals(15, updated.getStock());
    }

    @Test
    void shouldDecreaseStock() {
        Product product = createProduct(15);

        InventoryMovementResponse response =
                inventoryService.adjustStock(
                        product.getId(),
                        new InventoryMovementRequest(
                                -3,
                                "Salida de almacén"
                        )
                );

        assertEquals(12, response.stockAfter());

        assertEquals(
                12,
                productRepository.findById(product.getId())
                        .orElseThrow()
                        .getStock()
        );
    }

    @Test
    void shouldRejectInsufficientStock() {
        Product product = createProduct(5);

        assertThrows(
                ResponseStatusException.class,
                () -> inventoryService.adjustStock(
                        product.getId(),
                        new InventoryMovementRequest(
                                -100,
                                "Salida sin stock"
                        )
                )
        );

        assertEquals(
                5,
                productRepository.findById(product.getId())
                        .orElseThrow()
                        .getStock()
        );

        assertTrue(
                movementRepository
                        .findByProductIdOrderByCreatedAtDescIdDesc(
                                product.getId()
                        )
                        .isEmpty()
        );
    }

    @Test
    void shouldRegisterMovementHistory() {
        Product product = createProduct(5);

        inventoryService.adjustStock(
                product.getId(),
                new InventoryMovementRequest(10, "Entrada")
        );

        inventoryService.adjustStock(
                product.getId(),
                new InventoryMovementRequest(-3, "Salida")
        );

        var movements = inventoryService.history(product.getId());

        assertEquals(2, movements.size());
        assertEquals(-3, movements.get(0).quantityChange());
        assertEquals(10, movements.get(1).quantityChange());
    }



@Test
void shouldPreventOversellingWhenRequestsAreConcurrent()
        throws Exception {

    Product product = createProduct(5);
    Long productId = product.getId();

    ExecutorService executor = Executors.newFixedThreadPool(2);
    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);

    Callable<String> purchase = () -> {
        ready.countDown();
        start.await();

        try {
            inventoryService.adjustStock(
                    productId,
                    new InventoryMovementRequest(
                            -4,
                            "Compra simultánea"
                    )
            );
            return "SUCCESS";

        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode().value() == 409) {
                return "CONFLICT";
            }
            throw ex;
        }
    };

    try {
        Future<String> first = executor.submit(purchase);
        Future<String> second = executor.submit(purchase);

        assertTrue(ready.await(10, TimeUnit.SECONDS));
        start.countDown();

        List<String> results = List.of(
                first.get(20, TimeUnit.SECONDS),
                second.get(20, TimeUnit.SECONDS)
        );

        assertEquals(
                1,
                results.stream()
                        .filter("SUCCESS"::equals)
                        .count()
        );

        assertEquals(
                1,
                results.stream()
                        .filter("CONFLICT"::equals)
                        .count()
        );

        Product updated = productRepository
                .findById(productId)
                .orElseThrow();

        assertEquals(1, updated.getStock());

        var movements = inventoryService.history(productId);
        assertEquals(1, movements.size());
        assertEquals(-4, movements.get(0).quantityChange());

    } finally {
        start.countDown();
        executor.shutdownNow();
    }
}

}
