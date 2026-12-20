package com.restockservice.client;

/** inventory-service's answer to a restock (fields match its RestockResponse). */
public record InventoryRestockResult(String skuCode, int quantityAdded, int newQuantity) {
}
