package com.ebank.customerservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO d'entree pour la creation / mise a jour d'un client.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Donnees pour creer ou modifier un client")
public class CustomerRequestDTO {

    @NotBlank(message = "Le nom du client est obligatoire")
    @Schema(description = "Nom complet du client", example = "John Doe")
    private String name;

    @NotBlank(message = "L'email du client est obligatoire")
    @Email(message = "Le format de l'email est invalide")
    @Schema(description = "Adresse email du client", example = "john.doe@ebank.com")
    private String email;
}
