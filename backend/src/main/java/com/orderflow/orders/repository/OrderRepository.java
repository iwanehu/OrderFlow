package com.orderflow.orders.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.orderflow.orders.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Long>{
    
}
