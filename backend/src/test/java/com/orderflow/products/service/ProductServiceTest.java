
package com.orderflow.products.service;

import com.orderflow.products.dto.ProductRequest;
import com.orderflow.products.dto.ProductResponse;
import com.orderflow.products.entity.Product;
import com.orderflow.products.mapper.ProductMapper;
import com.orderflow.products.repository.ProductRepository;
import com.orderflow.inventory.repository.InventoryMovementRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import com.orderflow.products.dto.ProductUpdateRequest;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository repository;

    @Mock
private InventoryMovementRepository movementRepository;

    private ProductService service;

    private ProductRequest request;

    @BeforeEach
    void setUp() {
        ProductMapper mapper = new ProductMapper();

service = new ProductService(
        repository,
        mapper,
        movementRepository
);
        request = new ProductRequest(
                "Teclado mecánico",
                "Teclado RGB",
                new BigDecimal("89.99"),
                15
        );
    }

 

@Test
void shouldCreateProduct() {

    when(repository.save(any(Product.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

    ProductResponse response = service.create(request);

    // Verificar datos del producto
    assertEquals("Teclado mecánico", response.name());
    assertEquals("89.99", response.price());
    assertEquals(15, response.stock());

    // Verificar que se guarda el producto
    verify(repository, times(1))
            .save(any(Product.class));

    // Verificar que se registra el stock inicial
    verify(movementRepository, times(1))
            .save(argThat(movement ->
                    movement.getQuantityChange() == 15
                    && movement.getStockAfter() == 15
                    && "INITIAL_STOCK".equals(movement.getReason())
            ));
}


    @Test
    void shouldReturnEmptyProductList() {

        when(repository.findAll()).thenReturn(List.of());

        List<ProductResponse> products = service.findAll();

        assertTrue(products.isEmpty());

        verify(repository).findAll();
    }

    @Test
    void shouldThrowExceptionWhenProductNotFound() {

        when(repository.findById(999L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.findById(999L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(repository).findById(999L);
    }



@Test
void shouldUpdateProduct() {
    Product product = new Product(
            "Teclado antiguo",
            "Descripción antigua",
            new BigDecimal("50.00"),
            5
    );

    when(repository.findById(1L))
            .thenReturn(Optional.of(product));

    when(repository.save(any(Product.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

    ProductUpdateRequest updateRequest =
            new ProductUpdateRequest(
                    "Teclado mecánico",
                    "Teclado RGB",
                    new BigDecimal("89.99")
            );

    ProductResponse response =
            service.update(1L, updateRequest);

    assertEquals("Teclado mecánico", response.name());
    assertEquals("Teclado RGB", response.description());
    assertEquals("89.99", response.price());

    // El stock original debe conservarse.
    assertEquals(5, response.stock());

    verify(repository).findById(1L);
    verify(repository).save(product);
}


@Test
void shouldDeleteProduct() {
    Product product = new Product(
            "Teclado mecánico",
            "Teclado RGB",
            new BigDecimal("89.99"),
            15
    );

    when(repository.findById(1L))
            .thenReturn(Optional.of(product));

    service.delete(1L);

    verify(repository).findById(1L);
    verify(repository).delete(product);
}

@Test
void shouldNotDeleteNonexistentProduct() {
    when(repository.findById(999L))
            .thenReturn(Optional.empty());

    ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.delete(999L)
    );

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

    verify(repository, never()).delete(any(Product.class));
}

}
