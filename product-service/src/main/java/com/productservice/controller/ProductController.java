package com.productservice.controller;

import com.productservice.dto.ProductRequest;
import com.productservice.dto.ProductResponse;
import com.productservice.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Resource-oriented API: /api/products names the collection, the HTTP method carries the action.
 * Gateway route predicate: Path=/api/products/** (api-gateway application.properties).
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService ;

    /** POST /api/products: 201 Created with the created product and a Location header. */
    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(@RequestBody ProductRequest productRequest) {
        ProductResponse created = productService.createProduct(productRequest) ;
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri() ;
        return ResponseEntity.created(location).body(created) ;
    }

    /** GET /api/products: the whole collection. */
    @GetMapping
    public List<ProductResponse> fetchAllProducts() {
        return productService.fetchAllProducts() ;
    }
}
