package com.restockservice.exception;

/** inventory-service is down, unreachable or failing: an infrastructure failure, reported as 503. */
public class InventoryUnavailableException extends RuntimeException {
    public InventoryUnavailableException(String message) {
        super(message);
    }

    public InventoryUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
