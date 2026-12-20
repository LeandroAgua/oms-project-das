package com.inventoryservice.controller;

import com.inventoryservice.dto.InventoryResponse;
import com.inventoryservice.dto.RestockRequest;
import com.inventoryservice.dto.RestockResponse;
import com.inventoryservice.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Internal API (no gateway route). Callers reach it through Eureka as http://inventory-service.
 */
@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
@Slf4j
public class InventoryController {

    private final InventoryService inventoryService ;

    /**
     * Artificial delay for the "inventory slow" scenario, in milliseconds. 0 (off) by default.
     * Turn it on at start-up, e.g. --inventory.restock.delay-ms=5000
     */
    @Value("${inventory.restock.delay-ms:0}")
    private long restockDelayMs;

//    eg: http://localhost:8082/api/inventory?skuCode=iphone_13&skuCode=iphone_14
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<InventoryResponse> isInStock(@RequestParam List<String> skuCode) {
        return inventoryService.isInStock(skuCode) ;
    }

    /**
     * POST /api/inventory/{skuCode}/restocks {"quantity": 20}: creates a restock of that SKU.
     * 201 with the new stock level; 404 for an unknown SKU; 400 for a quantity <= 0.
     */
    @PostMapping("/{skuCode}/restocks")
    @ResponseStatus(HttpStatus.CREATED)
    public RestockResponse restock(@PathVariable String skuCode, @RequestBody RestockRequest request)
            throws InterruptedException {
        if (restockDelayMs > 0) {
            log.warn("Simulating a slow inventory: sleeping {} ms before restocking {}", restockDelayMs, skuCode);
            Thread.sleep(restockDelayMs);
        }
        return inventoryService.restock(skuCode, request.quantity()) ;
    }
}
