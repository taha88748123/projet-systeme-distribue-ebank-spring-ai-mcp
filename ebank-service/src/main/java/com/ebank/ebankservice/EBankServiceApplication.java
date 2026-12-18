package com.ebank.ebankservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Microservice de gestion des comptes bancaires E-Bank.
 * - API REST : /api/accounts
 * - Communication OpenFeign vers customer-service
 * - Tolerance aux pannes : Resilience4j Circuit Breaker (instance "customerService")
 * - Outils MCP exposes aux agents IA via le serveur MCP (transport SSE)
 */
@SpringBootApplication
@EnableFeignClients
public class EBankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EBankServiceApplication.class, args);
    }
}
