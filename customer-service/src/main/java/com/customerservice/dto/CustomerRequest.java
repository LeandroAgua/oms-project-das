package com.customerservice.dto;

/** Body of POST /api/customer. */
public record CustomerRequest(String name, String email) {
}
