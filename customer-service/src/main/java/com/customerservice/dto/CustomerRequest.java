package com.customerservice.dto;

/** Body of POST /api/customers. */
public record CustomerRequest(String name, String email) {
}
