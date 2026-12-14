
package com.orderflow.products.repository;

import com.orderflow.products.entity.Product;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Testcontainers
class ProductRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private ProductRepository repository;

    @Test
    void shouldSaveProduct() {
        Product product = new Product(
                "Monitor 27 pulgadas",
                "Monitor IPS",
                new BigDecimal("199.99"),
                10
        );

        Product saved = repository.saveAndFlush(product);

        assertNotNull(saved.getId());
        assertEquals("Monitor 27 pulgadas", saved.getName());
        assertEquals(new BigDecimal("199.99"), saved.getPrice());
    }

    @Test
    void shouldFindSavedProduct() {
        Product product = new Product(
                "Ratón inalámbrico",
                "Ratón Bluetooth",
                new BigDecimal("29.99"),
                25
        );

        Product saved = repository.saveAndFlush(product);

        var found = repository.findById(saved.getId());

        assertTrue(found.isPresent());
        assertEquals("Ratón inalámbrico", found.get().getName());
        assertEquals(25, found.get().getStock());
    }

    @Test
    void shouldRejectNegativeStock() {
        Product product = new Product(
                "Producto inválido",
                "Stock negativo",
                new BigDecimal("15.00"),
                -5
        );

        assertThrows(
                org.springframework.dao.DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(product)
        );
    }
}
