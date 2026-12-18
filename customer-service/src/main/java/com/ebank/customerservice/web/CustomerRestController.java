package com.ebank.customerservice.web;

import com.ebank.customerservice.dto.CustomerRequestDTO;
import com.ebank.customerservice.dto.CustomerResponseDTO;
import com.ebank.customerservice.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST des clients (exposee directement sur le port 8081 et via la gateway sur /api/customers).
 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Tag(name = "Customers", description = "Gestion des clients E-Bank")
public class CustomerRestController {

    private final CustomerService customerService;

    @GetMapping
    @Operation(summary = "Lister tous les clients")
    public List<CustomerResponseDTO> listCustomers() {
        return customerService.listCustomers();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Recuperer un client par son identifiant")
    public CustomerResponseDTO getCustomerById(@PathVariable Long id) {
        return customerService.getCustomerById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Creer un nouveau client")
    public CustomerResponseDTO createCustomer(@Valid @RequestBody CustomerRequestDTO request) {
        return customerService.createCustomer(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre a jour un client existant")
    public CustomerResponseDTO updateCustomer(@PathVariable Long id,
                                              @Valid @RequestBody CustomerRequestDTO request) {
        return customerService.updateCustomer(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un client")
    public void deleteCustomer(@PathVariable Long id) {
        customerService.deleteCustomer(id);
    }

    @GetMapping("/search")
    @Operation(summary = "Rechercher des clients par nom ou email")
    public List<CustomerResponseDTO> searchCustomers(
            @RequestParam @Parameter(description = "Mot cle (nom ou email)") String keyword) {
        return customerService.searchCustomers(keyword);
    }
}
