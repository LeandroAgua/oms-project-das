package com.restockservice.service;

import com.restockservice.client.InventoryClient;
import com.restockservice.client.InventoryRestockResult;
import com.restockservice.dto.RestockRequest;
import com.restockservice.dto.RestockResponse;
import com.restockservice.exception.InvalidRestockException;
import com.restockservice.model.Restock;
import com.restockservice.repository.RestockRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class RestockService {

    private static final Logger log = LoggerFactory.getLogger(RestockService.class);

    private final InventoryClient inventoryClient;
    private final RestockRepository restockRepository;

    public RestockService(InventoryClient inventoryClient, RestockRepository restockRepository) {
        this.inventoryClient = inventoryClient;
        this.restockRepository = restockRepository;
    }

    /**
     * Asks inventory to add the stock first; the restock is recorded only if inventory confirmed it.
     * Any error from inventory propagates before save(), so nothing is recorded on failure.
     *
     * Retry decision: no automatic retry. A restock is a write: if inventory applied it but
     * the response was lost (timeout), retrying would add the stock twice. The client gets
     * a 503 saying nothing was recorded and decides; it can check the stock first.
     */
    public RestockResponse restock(RestockRequest request) {
        if (request.skuCode() == null || request.skuCode().isBlank()) {
            throw new InvalidRestockException("skuCode is required");
        }
        InventoryRestockResult confirmed = inventoryClient.restock(request.skuCode(), request.quantity());

        Restock restock = restockRepository.save(new Restock(
                UUID.randomUUID().toString(),
                confirmed.skuCode(),
                confirmed.quantityAdded(),
                Instant.now(),
                confirmed.newQuantity()));
        log.info("Restock {} recorded: {} +{} -> {}", restock.id(), restock.skuCode(),
                restock.quantity(), restock.newStockLevel());
        return toResponse(restock);
    }

    public List<RestockResponse> getAllRestocks() {
        return restockRepository.findAll().stream().map(RestockService::toResponse).toList();
    }

    public Optional<RestockResponse> getRestock(String id) {
        return restockRepository.findById(id).map(RestockService::toResponse);
    }

    private static RestockResponse toResponse(Restock r) {
        return new RestockResponse(r.id(), r.skuCode(), r.quantity(), r.restockedAt(), r.newStockLevel());
    }
}
