package com.restockservice.controller;

import com.restockservice.dto.RestockRequest;
import com.restockservice.dto.RestockResponse;
import com.restockservice.service.RestockService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Restocks are a resource: POST creates one, GET lists them.
 * The gateway route Path=/api/restocks/** sends these requests to lb://restock-service.
 */
@RestController
@RequestMapping("/api/restocks")
public class RestockController {

    private final RestockService restockService;

    public RestockController(RestockService restockService) {
        this.restockService = restockService;
    }

    /** 201 with the recorded restock; 404 unknown SKU; 400 invalid quantity; 503 inventory unavailable. */
    @PostMapping
    public ResponseEntity<RestockResponse> createRestock(@RequestBody RestockRequest request) {
        RestockResponse created = restockService.restock(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    /** All recorded restocks, newest first. */
    @GetMapping
    public List<RestockResponse> getAllRestocks() {
        return restockService.getAllRestocks();
    }

    @GetMapping("/{id}")
    public ResponseEntity<RestockResponse> getRestock(@PathVariable String id) {
        return ResponseEntity.of(restockService.getRestock(id));
    }
}
