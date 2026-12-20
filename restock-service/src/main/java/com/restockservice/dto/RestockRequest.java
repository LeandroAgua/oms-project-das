package com.restockservice.dto;

/** Body of POST /api/restocks. */
public record RestockRequest(String skuCode, Integer quantity) {
}
