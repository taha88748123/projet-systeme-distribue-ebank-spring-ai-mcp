package com.ebank.discoveryservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Serveur de decouverte (annuaire) Eureka du projet E-Bank.
 * Tous les microservices (customer-service, ebank-service, gateway-service, ebank-bot)
 * s'y enregistrent et y recuperent les instances disponibles.
 */
@SpringBootApplication
@EnableEurekaServer
public class DiscoveryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DiscoveryServiceApplication.class, args);
    }
}
