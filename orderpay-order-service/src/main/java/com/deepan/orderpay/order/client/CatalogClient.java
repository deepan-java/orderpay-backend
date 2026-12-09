
package com.deepan.orderpay.order.client;

import com.deepan.orderpay.order.dto.ProductResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class CatalogClient {

    private final RestClient restClient;

    public CatalogClient(RestClient.Builder builder) {
        this.restClient = builder
                .baseUrl("http://localhost:8081")
                .build();
    }

    public ProductResponse getProductById(Long productId,String authorization) {
        return restClient.get()
                .uri("/api/v1/products/{id}", productId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve()
                .body(ProductResponse.class);
    }
}
