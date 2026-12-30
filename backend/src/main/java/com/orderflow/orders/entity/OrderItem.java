package com.orderflow.orders.entity;

import java.math.BigDecimal;

import jakarta.persistence.*;

@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

     @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;
    
    @Column(name = "product_id",nullable = false)
    private Long productId;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "unit_price",nullable = false,precision = 12,scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "line_total",nullable = false,precision = 12,scale = 2)
    private BigDecimal lineTotal;

    protected OrderItem() {
    
}
    public OrderItem(
            Long productId,
            Integer quantity,
            BigDecimal unitPrice
    ) {
        if (productId == null ||
                quantity == null ||
                quantity <= 0 ||
                unitPrice == null ||
                unitPrice.signum() < 0 ||
                unitPrice.scale() > 2) {
            throw new IllegalArgumentException(
                    "Invalid order item"
            );
        }

        this.productId = productId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;

        this.lineTotal = unitPrice.multiply(
                BigDecimal.valueOf(quantity)
        );
    }

    void setOrder(Order order){
        this.order= order;
    }

    public Long getId(){
        return id;
    }

    public Long getProductId(){
        return productId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }
}
