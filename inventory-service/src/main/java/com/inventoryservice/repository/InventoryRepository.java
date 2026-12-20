package com.inventoryservice.repository;

import com.inventoryservice.model.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    List<Inventory> findBySkuCodeIn(List<String> skuCode);

    Optional<Inventory> findBySkuCode(String skuCode);

    /**
     * Adds to the stock in one SQL UPDATE, so two restocks of the same SKU at the
     * same time cannot overwrite each other (no read-modify-write in Java).
     * Returns the number of rows changed: 0 means the SKU does not exist.
     */
    @Modifying(clearAutomatically = true)
    @Query("update Inventory i set i.quantity = i.quantity + :quantity where i.skuCode = :skuCode")
    int addQuantity(@Param("skuCode") String skuCode, @Param("quantity") int quantity);
}
