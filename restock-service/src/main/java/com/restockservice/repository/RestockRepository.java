package com.restockservice.repository;

import com.restockservice.model.Restock;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory storage, like the customer-service template: lost on restart,
 * not shared between instances.
 */
@Repository
public class RestockRepository {

    private final Map<String, Restock> restocks = new ConcurrentHashMap<>();

    public Restock save(Restock restock) {
        restocks.put(restock.id(), restock);
        return restock;
    }

    /** Newest first. */
    public List<Restock> findAll() {
        return restocks.values().stream()
                .sorted(Comparator.comparing(Restock::restockedAt).reversed())
                .toList();
    }

    public Optional<Restock> findById(String id) {
        return Optional.ofNullable(restocks.get(id));
    }
}
