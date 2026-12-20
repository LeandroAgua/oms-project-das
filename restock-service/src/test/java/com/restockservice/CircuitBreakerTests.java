package com.restockservice;

import com.restockservice.client.InventoryClient;
import com.restockservice.repository.RestockRepository;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The real InventoryClient with its circuit breaker, in front of a fake inventory
 * (a stubbed HTTP exchange). Runs without Eureka or other services.
 */
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "restock.inventory-timeout=300ms",
        "resilience4j.circuitbreaker.instances.inventoryRestock.wait-duration-in-open-state=60s"
})
@AutoConfigureMockMvc
class CircuitBreakerTests {

    /** What the fake inventory does for the next calls. */
    static final AtomicReference<ExchangeFunction> inventory = new AtomicReference<>();
    /** How many requests actually reached the fake inventory. */
    static final AtomicInteger calls = new AtomicInteger();

    @TestConfiguration
    static class FakeInventory {
        @Bean
        @Primary
        WebClient.Builder fakeInventoryWebClient() {
            return WebClient.builder().exchangeFunction(request -> {
                calls.incrementAndGet();
                return inventory.get().exchange(request);
            });
        }
    }

    @Autowired MockMvc mockMvc;
    @Autowired CircuitBreakerRegistry registry;
    @Autowired RestockRepository restockRepository;

    CircuitBreaker breaker;

    @BeforeEach
    void reset() {
        breaker = registry.circuitBreaker(InventoryClient.BREAKER);
        breaker.reset();
        calls.set(0);
    }

    static ExchangeFunction answer(HttpStatus status, String json) {
        return request -> Mono.just(ClientResponse.create(status)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(json).build());
    }

    static ExchangeFunction down() {
        return request -> Mono.error(new WebClientRequestException(new ConnectException("Connection refused"),
                HttpMethod.POST, URI.create("http://inventory-service"), new HttpHeaders()));
    }

    void restock(String sku, int expectedStatus) throws Exception {
        mockMvc.perform(post("/api/restocks").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"" + sku + "\",\"quantity\":5}"))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void businessErrorsDoNotTripTheBreaker() throws Exception {
        inventory.set(answer(HttpStatus.NOT_FOUND, "{\"status\":404,\"detail\":\"Unknown SKU: nope\"}"));

        for (int i = 0; i < 10; i++) {
            restock("nope", 404);
        }

        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
        assertThat(breaker.getMetrics().getNumberOfFailedCalls()).isZero();
        assertThat(calls.get()).isEqualTo(10);
    }

    @Test
    void inventoryDownGives503ThenOpensAndFailsFast() throws Exception {
        inventory.set(down());

        for (int i = 0; i < 5; i++) {
            restock("iphone13_mini", 503);
        }
        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThat(calls.get()).isEqualTo(5);

        // Circuit open: the fallback answers 503 without calling inventory.
        mockMvc.perform(post("/api/restocks").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"iphone13_mini\",\"quantity\":5}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("circuit breaker is open")));
        assertThat(calls.get()).isEqualTo(5);
        assertThat(restockRepository.findAll()).isEmpty();
    }

    @Test
    void slowInventoryTimesOutAndCountsAsFailure() throws Exception {
        ExchangeFunction ok = answer(HttpStatus.CREATED,
                "{\"skuCode\":\"iphone13_mini\",\"quantityAdded\":5,\"newQuantity\":105}");
        inventory.set(request -> ok.exchange(request).delayElement(Duration.ofSeconds(5)));

        long start = System.nanoTime();
        restock("iphone13_mini", 503);
        long ms = (System.nanoTime() - start) / 1_000_000;

        assertThat(ms).isLessThan(2_000);  // roughly the 300 ms timeout, not the 5 s delay
        assertThat(breaker.getMetrics().getNumberOfFailedCalls()).isEqualTo(1);
    }
}
