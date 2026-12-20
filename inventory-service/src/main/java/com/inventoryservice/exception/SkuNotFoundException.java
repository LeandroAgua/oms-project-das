package com.inventoryservice.exception;

/** The SKU does not exist in the inventory: mapped to 404. */
public class SkuNotFoundException extends RuntimeException {
    public SkuNotFoundException(String skuCode) {
        super("Unknown SKU: " + skuCode);
    }
}
