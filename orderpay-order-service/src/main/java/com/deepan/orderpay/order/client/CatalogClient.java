
package com.deepan.orderpay.order.client;

import com.deepan.orderpay.order.dto.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class CatalogClient {

    private final RestTemplate restTemplate;
    private final String internalServiceKey;

    public CatalogClient(
            RestTemplate restTemplate,
            @Value("${app.security.internal-service-key}")
            String internalServiceKey) {

        this.restTemplate = restTemplate;
        this.internalServiceKey = internalServiceKey;
    }

    // Fetch product details using the customer's JWT
    public ProductResponse getProductById(
            Long productId,
            String authorization) {

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authorization);

        HttpEntity<Void> request = new HttpEntity<>(headers);

        return restTemplate.exchange(
                "http://localhost:8081/api/v1/products/{id}",
                org.springframework.http.HttpMethod.GET,
                request,
                ProductResponse.class,
                productId
        ).getBody();
    }

    // Reserve stock using internal service authentication
    public StockReservationResponse reserveStock(
            Long productId,
            int quantity) {

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Internal-Service-Key", internalServiceKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        StockReservationRequest body =
                new StockReservationRequest(quantity);

        HttpEntity<StockReservationRequest> request =
                new HttpEntity<>(body, headers);

        return restTemplate.postForObject(
                "http://localhost:8081/api/v1/products/{id}/stock-reservations",
                request,
                StockReservationResponse.class,
                productId
        );
    }

    // Release stock using internal service authentication
    public StockReleaseResponse releaseStock(
            Long productId,
            int quantity,
            String idempotencyKey) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Internal-Service-Key", internalServiceKey);
        headers.set("Idempotency-Key", idempotencyKey);
        headers.setContentType(MediaType.APPLICATION_JSON);
        StockReleaseRequest body =
                new StockReleaseRequest(quantity);
        HttpEntity<StockReleaseRequest> request =
                new HttpEntity<>(body, headers);
        return restTemplate.postForObject(
                "http://localhost:8081/api/v1/products/{id}/stock-releases",
                request,
                StockReleaseResponse.class,
                productId
        );
    }
}
