package com.ebank.ebankservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration Swagger / OpenAPI du ebank-service.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ebankServiceOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("EBank Service API - E-Bank")
                .description("API REST de gestion des comptes bancaires (OpenFeign + Resilience4j Circuit Breaker)")
                .version("1.0.0")
                .contact(new Contact().name("ENSET - Systemes Distribues")));
    }
}
