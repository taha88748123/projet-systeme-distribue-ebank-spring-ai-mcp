package com.ebank.customerservice.repository;

import com.ebank.customerservice.entities.Customer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test slice JPA du repository des clients (base H2 en memoire, aucun conteneur requis).
 */
@DataJpaTest
class CustomerRepositoryTest {

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void saveAndFindCustomer() {
        Customer saved = customerRepository.save(
                Customer.builder().name("Alice Martin").email("alice.martin@ebank.com").build());

        assertThat(saved.getId()).isNotNull();
        assertThat(customerRepository.findById(saved.getId()))
                .isPresent()
                .get()
                .extracting(Customer::getName, Customer::getEmail)
                .containsExactly("Alice Martin", "alice.martin@ebank.com");
    }

    @Test
    void searchByNameOrEmailIsCaseInsensitive() {
        customerRepository.saveAll(List.of(
                Customer.builder().name("John Doe").email("john.doe@ebank.com").build(),
                Customer.builder().name("Jane Smith").email("jane.smith@ebank.com").build(),
                Customer.builder().name("Rachid Alaoui").email("rachid.alaoui@ebank.com").build()
        ));

        List<Customer> byName = customerRepository
                .findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase("jo", "jo");
        List<Customer> byEmail = customerRepository
                .findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase("rachid", "rachid");

        assertThat(byName).extracting(Customer::getName).containsExactly("John Doe");
        assertThat(byEmail).extracting(Customer::getName).containsExactly("Rachid Alaoui");
    }

    @Test
    void deleteCustomerRemovesItFromDatabase() {
        Customer saved = customerRepository.save(
                Customer.builder().name("Temp Client").email("temp@ebank.com").build());

        customerRepository.deleteById(saved.getId());

        assertThat(customerRepository.findById(saved.getId())).isEmpty();
    }
}
