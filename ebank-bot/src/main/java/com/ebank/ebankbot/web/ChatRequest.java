package com.ebank.ebankbot.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Corps de la requete POST /api/chat.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Question adressee a l'agent IA E-Bank")
public class ChatRequest {

    @NotBlank(message = "Le message est obligatoire")
    @Schema(description = "Question en langage naturel", example = "Quels sont les clients de la banque ?")
    private String message;

    @Schema(description = "Identifiant de conversation pour conserver le contexte (optionnel)", example = "conv-1")
    private String conversationId;
}
