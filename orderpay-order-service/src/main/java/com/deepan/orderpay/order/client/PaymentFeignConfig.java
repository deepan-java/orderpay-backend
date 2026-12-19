package com.deepan.orderpay.order.client;

import feign.Retryer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentFeignConfig {

    @Bean
    public Retryer paymentRetryer() {
        return new Retryer.Default(
                1000,
                2000,
                3
        );
    }
}