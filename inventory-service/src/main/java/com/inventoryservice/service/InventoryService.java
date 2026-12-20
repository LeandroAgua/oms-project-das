package com.inventoryservice.service;

import com.inventoryservice.dto.InventoryResponse;
import com.inventoryservice.dto.RestockResponse;
import com.inventoryservice.exception.InvalidQuantityException;
import com.inventoryservice.exception.SkuNotFoundException;
import com.inventoryservice.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    @Transactional(readOnly = true)
    public List<InventoryResponse> isInStock(List<String> skuCode) {
         return inventoryRepository.findBySkuCodeIn(skuCode)
                 .stream()
                 .map(inventory -> InventoryResponse.builder()
                         .skuCode(inventory.getSkuCode())
                         .isInStock( inventory.getQuantity() > 0)
                         .build()).toList() ;
    }

    /** Adds quantity to the SKU's stock and returns the new stock level. */
    @Transactional
    public RestockResponse restock(String skuCode, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new InvalidQuantityException(quantity);
        }
        if (inventoryRepository.addQuantity(skuCode, quantity) == 0) {
            throw new SkuNotFoundException(skuCode);
        }
        int newQuantity = inventoryRepository.findBySkuCode(skuCode)
                .orElseThrow(() -> new SkuNotFoundException(skuCode))
                .getQuantity();
        log.info("Restocked {} by {}: new quantity {}", skuCode, quantity, newQuantity);
        return new RestockResponse(skuCode, quantity, newQuantity);
    }
}
