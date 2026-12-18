package com.ebank.customerservice.config;

import com.ebank.customerservice.entities.Customer;
import com.ebank.customerservice.repository.CustomerRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Jeu de donnees de demonstration (3 clients) insere au premier demarrage.
 * Place dans une @Configuration separee pour ne pas etre charge dans les tests slices
 * (@DataJpaTest / @WebMvcTest). Desactivable avec app.seed.enabled=false.
 */
@Configuration
public class SeedDataConfig {

    @Bean
    CommandLineRunner seedCustomers(CustomerRepository customerRepository,
                                    @Value("${app.seed.enabled:true}") boolean seedEnabled) {
        return args -> {
            if (!seedEnabled || customerRepository.count() > 0) {
                return;
            }
            customerRepository.saveAll(List.of(
                    Customer.builder().name("John Doe").email("john.doe@ebank.com").build(),
                    Customer.builder().name("Jane Smith").email("jane.smith@ebank.com").build(),
                    Customer.builder().name("Rachid Alaoui").email("rachid.alaoui@ebank.com").build()
            ));
        };
    }
}
