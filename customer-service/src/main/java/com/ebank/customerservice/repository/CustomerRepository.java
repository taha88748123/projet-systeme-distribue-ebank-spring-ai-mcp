package com.ebank.customerservice.repository;

import com.ebank.customerservice.entities.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repository JPA des clients.
 */
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    /**
     * Recherche les clients dont le nom ou l'email contient le mot cle (insensible a la casse).
     */
    List<Customer> findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(String nameKeyword, String emailKeyword);
}
