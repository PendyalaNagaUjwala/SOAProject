package com.klu.soa.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.klu.soa.entity.DeliveryPartner;
import com.klu.soa.repository.DeliveryPartnerRepository;

@Configuration
public class PartnerInitializer {
    @Bean
    CommandLineRunner seedDeliveryPartners(DeliveryPartnerRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                DeliveryPartner localCourier = new DeliveryPartner();
                localCourier.setName("Apothecary Local Courier");
                repository.save(localCourier);
            }
        };
    }
}
