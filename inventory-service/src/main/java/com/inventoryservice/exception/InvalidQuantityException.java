package com.inventoryservice.exception;

/** The restock quantity is missing, zero or negative: mapped to 400. */
public class InvalidQuantityException extends RuntimeException {
    public InvalidQuantityException(Integer quantity) {
        super("Quantity must be a positive number, got: " + quantity);
    }
}
