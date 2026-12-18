package com.ebank.customerservice.service;

import com.ebank.customerservice.dto.CustomerRequestDTO;
import com.ebank.customerservice.dto.CustomerResponseDTO;
import com.ebank.customerservice.entities.Customer;
import com.ebank.customerservice.exception.CustomerNotFoundException;
import com.ebank.customerservice.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Logique metier de gestion des clients.
 */
@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;

    @Transactional(readOnly = true)
    public List<CustomerResponseDTO> listCustomers() {
        return customerRepository.findAll()
                .stream()
                .map(CustomerResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponseDTO getCustomerById(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
        return CustomerResponseDTO.fromEntity(customer);
    }

    @Transactional
    public CustomerResponseDTO createCustomer(CustomerRequestDTO request) {
        Customer customer = Customer.builder()
                .name(request.getName().trim())
                .email(request.getEmail().trim())
                .build();
        return CustomerResponseDTO.fromEntity(customerRepository.save(customer));
    }

    @Transactional
    public CustomerResponseDTO updateCustomer(Long id, CustomerRequestDTO request) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
        customer.setName(request.getName().trim());
        customer.setEmail(request.getEmail().trim());
        return CustomerResponseDTO.fromEntity(customerRepository.save(customer));
    }

    @Transactional
    public void deleteCustomer(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
        customerRepository.delete(customer);
    }

    /**
     * Recherche par mot cle sur le nom ou l'email. Si le mot cle est vide, retourne tous les clients.
     */
    @Transactional(readOnly = true)
    public List<CustomerResponseDTO> searchCustomers(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return listCustomers();
        }
        String trimmed = keyword.trim();
        return customerRepository
                .findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(trimmed, trimmed)
                .stream()
                .map(CustomerResponseDTO::fromEntity)
                .toList();
    }
}
