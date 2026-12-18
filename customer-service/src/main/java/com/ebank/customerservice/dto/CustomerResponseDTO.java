package com.ebank.customerservice.dto;

import com.ebank.customerservice.entities.Customer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO de sortie representant un client.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Client E-Bank")
public class CustomerResponseDTO {

    @Schema(description = "Identifiant du client", example = "1")
    private Long id;

    @Schema(description = "Nom complet du client", example = "John Doe")
    private String name;

    @Schema(description = "Adresse email du client", example = "john.doe@ebank.com")
    private String email;

    /**
     * Convertit une entite Customer en DTO de reponse.
     */
    public static CustomerResponseDTO fromEntity(Customer customer) {
        return CustomerResponseDTO.builder()
                .id(customer.getId())
                .name(customer.getName())
                .email(customer.getEmail())
                .build();
    }
}
