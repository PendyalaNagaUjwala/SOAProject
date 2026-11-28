package com.klu.soa.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {
    @Bean
    @Primary
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    @LoadBalanced
    @Qualifier("loadBalancedRestClientBuilder")
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public RestClient medicineRestClient(
                                         @Qualifier("loadBalancedRestClientBuilder") RestClient.Builder builder,
                                         @Value("${medicine.service.url}") String medicineServiceUrl) {
        return builder.baseUrl(medicineServiceUrl).build();
    }

    @Bean
    public RestClient userRestClient(
                                     @Qualifier("loadBalancedRestClientBuilder") RestClient.Builder builder,
                                     @Value("${user.service.url}") String userServiceUrl) {
        return builder.baseUrl(userServiceUrl).build();
    }
}