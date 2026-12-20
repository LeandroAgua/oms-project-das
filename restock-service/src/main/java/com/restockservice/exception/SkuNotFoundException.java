package com.restockservice.exception;

/** inventory-service does not know the SKU: a business error, passed on as 404. */
public class SkuNotFoundException extends RuntimeException {
    public SkuNotFoundException(String skuCode, String detail) {
        super(detail == null || detail.isBlank() ? "Unknown SKU: " + skuCode : detail);
    }
}
