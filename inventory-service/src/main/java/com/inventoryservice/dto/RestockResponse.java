package com.inventoryservice.dto;

/**
 * Result of a restock: the SKU, how much was added, and the stock level after the restock.
 */
public record RestockResponse(String skuCode, int quantityAdded, int newQuantity) {
}
