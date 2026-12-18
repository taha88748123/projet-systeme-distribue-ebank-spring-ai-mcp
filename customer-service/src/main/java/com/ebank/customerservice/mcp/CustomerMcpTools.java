package com.ebank.customerservice.mcp;

import com.ebank.customerservice.dto.CustomerRequestDTO;
import com.ebank.customerservice.dto.CustomerResponseDTO;
import com.ebank.customerservice.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Outils MCP (Model Context Protocol) exposes par le customer-service.
 * Ils sont appeles par l'agent IA (ebank-bot) via le serveur MCP du microservice.
 */
@Component
@RequiredArgsConstructor
public class CustomerMcpTools {

    private final CustomerService customerService;

    @Tool(name = "listCustomers", description = "Lister tous les clients de la banque E-Bank")
    public List<CustomerResponseDTO> listCustomers() {
        return customerService.listCustomers();
    }

    @Tool(name = "getCustomerById", description = "Recuperer un client E-Bank a partir de son identifiant")
    public CustomerResponseDTO getCustomerById(
            @ToolParam(description = "Identifiant unique du client") Long id) {
        return customerService.getCustomerById(id);
    }

    @Tool(name = "searchCustomers", description = "Rechercher des clients E-Bank dont le nom ou l'email contient le mot cle")
    public List<CustomerResponseDTO> searchCustomers(
            @ToolParam(description = "Mot cle de recherche (nom ou email)") String keyword) {
        return customerService.searchCustomers(keyword);
    }

    @Tool(name = "createCustomer", description = "Creer un nouveau client E-Bank avec un nom et un email")
    public CustomerResponseDTO createCustomer(
            @ToolParam(description = "Nom complet du client") String name,
            @ToolParam(description = "Adresse email du client") String email) {
        CustomerRequestDTO request = CustomerRequestDTO.builder()
                .name(name)
                .email(email)
                .build();
        return customerService.createCustomer(request);
    }
}
