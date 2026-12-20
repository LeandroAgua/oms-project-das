package com.restockservice.dto;

import java.time.Instant;

/** What the API returns for a recorded restock. */
public record RestockResponse(String id, String skuCode, int quantity, Instant restockedAt, int newStockLevel) {
}
