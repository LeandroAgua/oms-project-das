package com.restockservice.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps errors to statuses with a short JSON body: {"status", "title", "detail"}. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(SkuNotFoundException.class)
    public ProblemDetail skuNotFound(SkuNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(InvalidRestockException.class)
    public ProblemDetail invalid(InvalidRestockException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail unreadableBody(HttpMessageNotReadableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Request body must be JSON like {\"skuCode\": \"iphone13_mini\", \"quantity\": 20}");
    }

    @ExceptionHandler(InventoryUnavailableException.class)
    public ProblemDetail inventoryUnavailable(InventoryUnavailableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Inventory is unavailable, the restock was not recorded. Try again later. (" + ex.getMessage() + ")");
    }
}
