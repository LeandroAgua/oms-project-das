package com.restockservice.client;

import com.restockservice.exception.InventoryUnavailableException;
import com.restockservice.exception.InvalidRestockException;
import com.restockservice.exception.SkuNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * The only place that talks to inventory-service. Tests replace this class with a mock.
 *
 * Error mapping:
 *   404 from inventory  -> SkuNotFoundException      (business error, passed on as 404)
 *   400 from inventory  -> InvalidRestockException   (business error, passed on as 400)
 *   5xx / no connection -> InventoryUnavailableException (infrastructure failure, 503)
 *   (when no inventory instance is registered, the load balancer itself answers 503)
 */
@Component
public class InventoryClient {

    private final WebClient webClient;

    public InventoryClient(WebClient.Builder webClientBuilder,
                           @Value("${restock.inventory-base-url:http://inventory-service}") String inventoryBaseUrl) {
        this.webClient = webClientBuilder.baseUrl(inventoryBaseUrl).build();
    }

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
                    .block();
        } catch (WebClientRequestException e) {
            // Connection refused, unknown host, no instance in Eureka, ...
            throw new InventoryUnavailableException("inventory-service could not be reached", e);
        }
    }

    /** Reads the "detail" of inventory's problem-detail body, if there is one. */
    private static Mono<String> detail(ClientResponse response) {
        return response.bodyToMono(ProblemDetail.class)
                .map(p -> p.getDetail() == null ? "" : p.getDetail())
                .onErrorReturn("")
                .defaultIfEmpty("");
    }
}
