package com.ebank.ebankservice.dto;

import com.ebank.ebankservice.entities.AccountType;
import com.ebank.ebankservice.entities.BankAccount;
import com.ebank.ebankservice.model.Customer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * DTO de sortie representant un compte bancaire (avec le client enrichi si disponible).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Compte bancaire E-Bank")
public class BankAccountResponseDTO {

    @Schema(description = "Identifiant du compte", example = "1")
    private Long id;

    @Schema(description = "Solde du compte", example = "15000.0")
    private double balance;

    @Schema(description = "Date de creation du compte", example = "2026-01-15")
    private LocalDate createdAt;

    @Schema(description = "Devise du compte", example = "EUR")
    private String currency;

    @Schema(description = "Type de compte", example = "CURRENT")
    private AccountType type;

    @Schema(description = "Identifiant du client proprietaire", example = "1")
    private Long customerId;

    @Schema(description = "Client proprietaire (enrichi via customer-service, ou fallback si indisponible)")
    private Customer customer;

    /**
     * Convertit une entite BankAccount en DTO de reponse.
     */
    public static BankAccountResponseDTO fromEntity(BankAccount account) {
        return BankAccountResponseDTO.builder()
                .id(account.getId())
                .balance(account.getBalance())
                .createdAt(account.getCreatedAt())
                .currency(account.getCurrency())
                .type(account.getType())
                .customerId(account.getCustomerId())
                .customer(account.getCustomer())
                .build();
    }
}
