package com.restockservice.exception;

/** The restock request is invalid (e.g. quantity <= 0): a business error, passed on as 400. */
public class InvalidRestockException extends RuntimeException {
    public InvalidRestockException(String detail) {
        super(detail == null || detail.isBlank() ? "Invalid restock request" : detail);
    }
}
