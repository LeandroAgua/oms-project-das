package com.restockservice;

import com.restockservice.client.InventoryClient;
import com.restockservice.client.InventoryRestockResult;
import com.restockservice.exception.InventoryUnavailableException;
import com.restockservice.exception.InvalidRestockException;
import com.restockservice.exception.SkuNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Checks how InventoryClient translates inventory's answers, with a stubbed
 * HTTP exchange instead of a real inventory-service.
 */
class InventoryClientTests {

    private static InventoryClient clientAnswering(ExchangeFunction exchange) {
        return new InventoryClient(WebClient.builder().exchangeFunction(exchange), "http://inventory-service",
                java.time.Duration.ofSeconds(2));
    }

    private static ExchangeFunction answer(HttpStatus status, String json) {
        return request -> Mono.just(ClientResponse.create(status)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(json).build());
    }

    @Test
    void successReturnsNewQuantity() {
        InventoryClient client = clientAnswering(request -> {
            assertThat(request.method()).isEqualTo(HttpMethod.POST);
            assertThat(request.url().toString())
                    .isEqualTo("http://inventory-service/api/inventory/iphone13_mini/restocks");
            return answer(HttpStatus.CREATED,
                    "{\"skuCode\":\"iphone13_mini\",\"quantityAdded\":20,\"newQuantity\":120}").exchange(request);
        });

        InventoryRestockResult result = client.restock("iphone13_mini", 20);

        assertThat(result.newQuantity()).isEqualTo(120);
        assertThat(result.quantityAdded()).isEqualTo(20);
    }

    @Test
    void notFoundBecomesSkuNotFound() {
        InventoryClient client = clientAnswering(answer(HttpStatus.NOT_FOUND,
                "{\"status\":404,\"detail\":\"Unknown SKU: nope\"}"));

        assertThatThrownBy(() -> client.restock("nope", 1))
                .isInstanceOf(SkuNotFoundException.class)
                .hasMessage("Unknown SKU: nope");
    }

    @Test
    void badRequestBecomesInvalidRestock() {
        InventoryClient client = clientAnswering(answer(HttpStatus.BAD_REQUEST,
                "{\"status\":400,\"detail\":\"Quantity must be a positive number, got: 0\"}"));

        assertThatThrownBy(() -> client.restock("iphone13_mini", 0))
                .isInstanceOf(InvalidRestockException.class)
                .hasMessageContaining("positive");
    }

    @Test
    void serverErrorBecomesUnavailable() {
        InventoryClient client = clientAnswering(answer(HttpStatus.SERVICE_UNAVAILABLE, "{}"));

        assertThatThrownBy(() -> client.restock("iphone13_mini", 1))
                .isInstanceOf(InventoryUnavailableException.class);
    }

    @Test
    void connectionFailureBecomesUnavailable() {
        InventoryClient client = clientAnswering(request -> Mono.error(new WebClientRequestException(
                new ConnectException("Connection refused"), HttpMethod.POST,
                URI.create("http://inventory-service"), new HttpHeaders())));

        assertThatThrownBy(() -> client.restock("iphone13_mini", 1))
                .isInstanceOf(InventoryUnavailableException.class);
    }
}
