package com.orderflow.inventory.entity;

import java.time.Instant;

import jakarta.persistence.*;
import jakarta.persistence.Table;

@Entity
@Table(name = "inventory_movements")
public class InventoryMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(name = "product_id", nullable = false)
    private Long productId;


    @Column(name = "quantity_change", nullable = false)
    private Integer quantityChange;

    @Column(name = "stock_after", nullable = false)
    private Integer stockAfter;


    @Column(nullable = false,length = 255)
    private String reason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;


    protected InventoryMovement() {
        // Default constructor for JPA
    }

    public InventoryMovement(Long productId, Integer quantityChange, Integer stockAfter, String reason) {
        this.productId = productId;
        this.quantityChange = quantityChange;
        this.stockAfter = stockAfter;
        this.reason = reason;
        this.createdAt = Instant.now();
    }



    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public Integer getQuantityChange() {
        return quantityChange;
    }

    public Integer getStockAfter() {
        return stockAfter;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

}
