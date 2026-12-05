package com.customerservice.model;

/**
 * The stored entity. Kept separate from the request/response DTOs so the API
 * and the storage can evolve independently (e.g. when a real database is added).
 */
public record Customer(String id, String name, String email) {
}
