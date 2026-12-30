
package com.orderflow.orders.service;

import com.orderflow.inventory.repository.InventoryMovementRepository;
import com.orderflow.orders.dto.CreateOrderRequest;
import com.orderflow.orders.dto.OrderItemRequest;
import com.orderflow.orders.dto.OrderResponse;
import com.orderflow.orders.entity.OrderStatus;
import com.orderflow.orders.repository.OrderRepository;
import com.orderflow.products.entity.Product;
import com.orderflow.products.repository.ProductRepository;
import com.orderflow.inventory.dto.InventoryMovementRequest;
import com.orderflow.inventory.service.InventoryService;
import com.orderflow.orders.entity.Order;
import com.orderflow.orders.entity.OrderItem;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.support.TransactionTemplate;


import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class OrderServiceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private InventoryMovementRepository movementRepository;

    
    @Autowired
private InventoryService inventoryService;

@Autowired
private TransactionTemplate transactionTemplate;

    private Product createProduct(String name, String price, int stock) {
        return productRepository.saveAndFlush(
                new Product(
                        name,
                        "Producto para pruebas de pedidos",
                        new BigDecimal(price),
                        stock
                )
        );
    }

    private CreateOrderRequest request(Long productId, int quantity) {
        return new CreateOrderRequest(
                List.of(new OrderItemRequest(productId, quantity))
        );
    }

    private int stock(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow()
                .getStock();
    }

    @Test
    void shouldCreateOrderAndDecreaseStock() {

        Product product = createProduct("Monitor", "199.99", 10);

        OrderResponse response = orderService.create(
                request(product.getId(), 3)
        );

        assertNotNull(response.id());
        assertEquals(OrderStatus.CREATED, response.status());
        assertEquals(0, new BigDecimal("599.97")
                .compareTo(response.totalAmount()));
        assertEquals(1, response.items().size());

        assertEquals(7, stock(product.getId()));

        var movements = movementRepository
                .findByProductIdOrderByCreatedAtDescIdDesc(
                        product.getId()
                );

        assertEquals(1, movements.size());
        assertEquals(-3, movements.get(0).getQuantityChange());
        assertEquals(7, movements.get(0).getStockAfter());
        assertEquals(
                "ORDER:" + response.id(),
                movements.get(0).getReason()
        );

        OrderResponse stored = orderService.findById(response.id());
        assertEquals(response.id(), stored.id());
        assertEquals(1, stored.items().size());
    }

    @Test
    void shouldRejectInsufficientStockWithoutSavingOrder() {

        Product product = createProduct("Ratón", "29.99", 5);

        long ordersBefore = orderRepository.count();

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.create(request(product.getId(), 8))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(ordersBefore, orderRepository.count());
        assertEquals(5, stock(product.getId()));

        assertTrue(movementRepository
                .findByProductIdOrderByCreatedAtDescIdDesc(product.getId())
                .isEmpty());
    }

    @Test
    void shouldRejectDuplicateProducts() {

        Product product = createProduct("Teclado", "79.99", 10);

        long ordersBefore = orderRepository.count();

        CreateOrderRequest request = new CreateOrderRequest(
                List.of(
                        new OrderItemRequest(product.getId(), 2),
                        new OrderItemRequest(product.getId(), 3)
                )
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.create(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals(ordersBefore, orderRepository.count());
        assertEquals(10, stock(product.getId()));
    }

    @Test
    void shouldRollbackMultiProductOrderWhenStockIsInsufficient() {

        Product first = createProduct("Monitor", "199.99", 10);
        Product second = createProduct("Ratón", "29.99", 1);

        long ordersBefore = orderRepository.count();

        CreateOrderRequest request = new CreateOrderRequest(
                List.of(
                        new OrderItemRequest(first.getId(), 3),
                        new OrderItemRequest(second.getId(), 2)
                )
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.create(request)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(ordersBefore, orderRepository.count());

        assertEquals(10, stock(first.getId()));
        assertEquals(1, stock(second.getId()));

        assertTrue(movementRepository
                .findByProductIdOrderByCreatedAtDescIdDesc(first.getId())
                .isEmpty());

        assertTrue(movementRepository
                .findByProductIdOrderByCreatedAtDescIdDesc(second.getId())
                .isEmpty());
    }

    @Test
    void shouldPreventOversellingWhenOrdersAreConcurrent()
            throws Exception {

        Product product = createProduct("Disco SSD", "89.99", 5);
        Long productId = product.getId();

        long ordersBefore = orderRepository.count();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<String> purchase = () -> {
            ready.countDown();
            start.await();

            try {
                orderService.create(request(productId, 4));
                return "SUCCESS";
            } catch (ResponseStatusException exception) {
                if (exception.getStatusCode().value() == 409) {
                    return "CONFLICT";
                }
                throw exception;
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
                    results.stream().filter("SUCCESS"::equals).count()
            );

            assertEquals(
                    1,
                    results.stream().filter("CONFLICT"::equals).count()
            );

            assertEquals(1, stock(productId));
            assertEquals(ordersBefore + 1, orderRepository.count());

            var movements = movementRepository
                    .findByProductIdOrderByCreatedAtDescIdDesc(productId);

            assertEquals(1, movements.size());
            assertEquals(-4, movements.get(0).getQuantityChange());

        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }



@Test
void shouldRollbackOrderAndInventoryAfterUnexpectedFailure() {

    Product product = createProduct(
            "Monitor Rollback",
            "199.99",
            10
    );

    Long productId = product.getId();
    long ordersBefore = orderRepository.count();

    assertThrows(
            IllegalStateException.class,
            () -> transactionTemplate.execute(status -> {

                Order order = new Order();

                order.addItem(new OrderItem(
                        productId,
                        3,
                        product.getPrice()
                ));

                Order saved = orderRepository.saveAndFlush(order);

                inventoryService.adjustStock(
                        productId,
                        new InventoryMovementRequest(
                                -3,
                                "ORDER:" + saved.getId()
                        )
                );

                // Simular un fallo después de descontar stock
                throw new IllegalStateException(
                        "Simulated failure after stock deduction"
                );
            })
    );

    // El stock debe conservar su valor original
    assertEquals(
            10,
            productRepository.findById(productId)
                    .orElseThrow()
                    .getStock()
    );

    // El pedido no debe persistir
    assertEquals(ordersBefore, orderRepository.count());

    // El movimiento de inventario debe desaparecer
    assertTrue(
            movementRepository
                    .findByProductIdOrderByCreatedAtDescIdDesc(productId)
                    .isEmpty()
    );
}

}
