package com.ebank.ebankservice.dto;

import com.ebank.ebankservice.entities.AccountType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO d'entree pour la creation / mise a jour d'un compte bancaire.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Donnees pour creer ou modifier un compte bancaire")
public class BankAccountRequestDTO {

    @PositiveOrZero(message = "Le solde doit etre superieur ou egal a 0")
    @Schema(description = "Solde du compte", example = "15000.0")
    private double balance;

    @NotBlank(message = "La devise est obligatoire")
    @Schema(description = "Devise du compte", example = "EUR")
    private String currency;

    @NotNull(message = "Le type de compte est obligatoire (CURRENT ou SAVINGS)")
    @Schema(description = "Type de compte", example = "CURRENT")
    private AccountType type;

    @NotNull(message = "L'identifiant du client est obligatoire")
    @Positive(message = "L'identifiant du client doit etre positif")
    @Schema(description = "Identifiant du client proprietaire du compte", example = "1")
    private Long customerId;
}
