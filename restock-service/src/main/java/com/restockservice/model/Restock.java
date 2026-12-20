package com.restockservice.model;

import java.time.Instant;

/** A restock that inventory-service confirmed. */
public record Restock(String id, String skuCode, int quantity, Instant restockedAt, int newStockLevel) {
}
