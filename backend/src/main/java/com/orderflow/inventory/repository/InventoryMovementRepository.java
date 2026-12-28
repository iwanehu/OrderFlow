package com.orderflow.inventory.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import com.orderflow.inventory.entity.InventoryMovement;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {


    List<InventoryMovement> findByProductIdOrderByCreatedAtDesc(Long productId);
    List<InventoryMovement>
        findByProductIdOrderByCreatedAtDescIdDesc(
                Long productId
        );    
}
