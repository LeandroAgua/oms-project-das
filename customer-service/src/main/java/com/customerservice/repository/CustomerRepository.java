package com.customerservice.repository;

import com.customerservice.model.Customer;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory storage: data is lost on restart and not shared between instances.
 * The method names match Spring Data's, so this class can later be replaced by
 * an interface such as {@code JpaRepository<Customer, String>} or
 * {@code MongoRepository<Customer, String>} without touching the service.
 */
@Repository
public class CustomerRepository {

    private final Map<String, Customer> customers = new ConcurrentHashMap<>();

    public Customer save(Customer customer) {
        customers.put(customer.id(), customer);
        return customer;
    }

    public List<Customer> findAll() {
        return List.copyOf(customers.values());
    }

    public Optional<Customer> findById(String id) {
        return Optional.ofNullable(customers.get(id));
    }
}
