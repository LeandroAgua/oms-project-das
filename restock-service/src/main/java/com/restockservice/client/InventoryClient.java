package com.restockservice.client;

import com.restockservice.exception.InventoryUnavailableException;
import com.restockservice.exception.InvalidRestockException;
import com.restockservice.exception.SkuNotFoundException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeoutException;

/**
 * The only place that talks to inventory-service. Tests replace this class with a mock.
 *
 * Error mapping:
 *   404 from inventory  -> SkuNotFoundException      (business error, passed on as 404)
 *   400 from inventory  -> InvalidRestockException   (business error, passed on as 400)
 *   5xx / no connection -> InventoryUnavailableException (infrastructure failure, 503)
 *   slower than the timeout -> InventoryUnavailableException (infrastructure failure, 503)
 *   (when no inventory instance is registered, the load balancer itself answers 503)
 *
 * Resilience (Part 2):
 *   - The circuit breaker "inventoryRestock" (settings in application.properties) counts only
 *     InventoryUnavailableException as a failure. SkuNotFoundException and
 *     InvalidRestockException are ignored: they are answers, not failures.
 *   - No retry on purpose: a restock is a write. If inventory applied it but the response
 *     was lost (e.g. a timeout), a retry would add the stock twice.
 */
@Component
public class InventoryClient {

    /** Name of the circuit breaker instance; its settings live in application.properties. */
    public static final String BREAKER = "inventoryRestock";

    private final WebClient webClient;
    private final Duration timeout;

    public InventoryClient(WebClient.Builder webClientBuilder,
                           @Value("${restock.inventory-base-url:http://inventory-service}") String inventoryBaseUrl,
                           @Value("${restock.inventory-timeout:2s}") Duration timeout) {
        this.webClient = webClientBuilder.baseUrl(inventoryBaseUrl).build();
        this.timeout = timeout;
    }

    @CircuitBreaker(name = BREAKER, fallbackMethod = "inventoryUnavailable")
    public InventoryRestockResult restock(String skuCode, Integer quantity) {
        try {
            return webClient.post()
                    .uri("/api/inventory/{skuCode}/restocks", skuCode)
                    .bodyValue(Map.of("quantity", quantity == null ? 0 : quantity))
                    .retrieve()
                    .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(),
                            response -> detail(response).map(d -> new SkuNotFoundException(skuCode, d)))
                    .onStatus(status -> status.value() == HttpStatus.BAD_REQUEST.value(),
                            response -> detail(response).map(InvalidRestockException::new))
                    .onStatus(status -> status.is5xxServerError(),
                            response -> Mono.just(new InventoryUnavailableException(
                                    "inventory-service answered " + response.statusCode().value())))
                    .bodyToMono(InventoryRestockResult.class)
                    // Timeout: a slow inventory fails after `timeout` instead of hanging the caller.
                    .timeout(timeout)
                    .onErrorMap(TimeoutException.class, e -> new InventoryUnavailableException(
                            "inventory-service did not answer within " + timeout.toMillis() + " ms; it may still apply"
                                    + " the restock, so check the stock before trying again", e))
                    .block();
        } catch (WebClientRequestException e) {
            // Connection refused, unknown host, ...
            throw new InventoryUnavailableException("inventory-service could not be reached", e);
        }
    }

    /**
     * Fallback when the circuit is OPEN: the call to inventory is not even attempted.
     * Throws instead of returning a value, so the request ends as 503 and nothing is recorded.
     */
    @SuppressWarnings("unused")
    private InventoryRestockResult inventoryUnavailable(String skuCode, Integer quantity, CallNotPermittedException e) {
        throw new InventoryUnavailableException("circuit breaker is open, inventory is not called", e);
    }

    /**
     * Fallback for infrastructure failures (down, 5xx, timeout): reported as 503.
     * There is no fallback for SkuNotFoundException / InvalidRestockException, so those
     * pass through unchanged and keep their 404 / 400.
     */
    @SuppressWarnings("unused")
    private InventoryRestockResult inventoryUnavailable(String skuCode, Integer quantity, InventoryUnavailableException e) {
        throw e;
    }

    /** Reads the "detail" of inventory's problem-detail body, if there is one. */
    private static Mono<String> detail(ClientResponse response) {
        return response.bodyToMono(ProblemDetail.class)
                .map(p -> p.getDetail() == null ? "" : p.getDetail())
                .onErrorReturn("")
                .defaultIfEmpty("");
    }
}
