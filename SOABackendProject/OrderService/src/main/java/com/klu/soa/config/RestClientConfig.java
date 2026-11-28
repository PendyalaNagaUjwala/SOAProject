package com.klu.soa.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {
    @Bean
    @LoadBalanced
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public RestClient medicineRestClient(RestClient.Builder builder,
                                         @Value("${medicine.service.url}") String medicineServiceUrl) {
        return builder.baseUrl(medicineServiceUrl).build();
    }

    @Bean
    public RestClient userRestClient(RestClient.Builder builder,
                                     @Value("${user.service.url}") String userServiceUrl) {
        return builder.baseUrl(userServiceUrl).build();
    }

    @Bean
    public RestClient paymentRestClient(RestClient.Builder builder,
                                        @Value("${payment.service.url}") String paymentServiceUrl) {
        return builder.baseUrl(paymentServiceUrl).build();
    }

    @Bean
    public RestClient deliveryRestClient(RestClient.Builder builder,
                                         @Value("${delivery.service.url}") String deliveryServiceUrl) {
        return builder.baseUrl(deliveryServiceUrl).build();
    }
}