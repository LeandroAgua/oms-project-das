package com.customerservice.dto;

/** What the API returns for a customer. */
public record CustomerResponse(String id, String name, String email) {
}
