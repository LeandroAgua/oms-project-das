package com.inventoryservice.dto;

/** Body of POST /api/inventory/{skuCode}/restocks. */
public record RestockRequest(Integer quantity) {
}
