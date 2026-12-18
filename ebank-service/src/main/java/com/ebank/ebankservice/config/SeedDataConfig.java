package com.ebank.ebankservice.config;

import com.ebank.ebankservice.entities.AccountType;
import com.ebank.ebankservice.entities.BankAccount;
import com.ebank.ebankservice.repository.BankAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.util.List;

/**
 * Jeu de donnees de demonstration (comptes des clients 1, 2 et 3) insere au premier demarrage.
 * Les comptes sont enregistres directement via le repository (sans appel Feign) pour que
 * ebank-service puisse demarrer meme si customer-service n'est pas encore pret.
 * Place dans une @Configuration separee pour ne pas etre charge dans les tests slices.
 * Desactivable avec app.seed.enabled=false.
 */
@Configuration
public class SeedDataConfig {

    @Bean
    CommandLineRunner seedAccounts(BankAccountRepository bankAccountRepository,
                                   @Value("${app.seed.enabled:true}") boolean seedEnabled) {
        return args -> {
            if (!seedEnabled || bankAccountRepository.count() > 0) {
                return;
            }
            LocalDate today = LocalDate.now();
            bankAccountRepository.saveAll(List.of(
                    BankAccount.builder().balance(15000.0).currency("EUR").type(AccountType.CURRENT)
                            .createdAt(today).customerId(1L).build(),
                    BankAccount.builder().balance(32000.0).currency("EUR").type(AccountType.SAVINGS)
                            .createdAt(today).customerId(1L).build(),
                    BankAccount.builder().balance(8500.0).currency("EUR").type(AccountType.CURRENT)
                            .createdAt(today).customerId(2L).build(),
                    BankAccount.builder().balance(12400.0).currency("EUR").type(AccountType.SAVINGS)
                            .createdAt(today).customerId(3L).build()
            ));
        };
    }
}
