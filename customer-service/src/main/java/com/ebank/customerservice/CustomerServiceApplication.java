package com.ebank.customerservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservice de gestion des clients de la banque E-Bank.
 * - API REST : /api/customers
 * - Outils MCP : exposes via le serveur MCP (transport SSE) aux agents IA
 */
@SpringBootApplication
public class CustomerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }
}
