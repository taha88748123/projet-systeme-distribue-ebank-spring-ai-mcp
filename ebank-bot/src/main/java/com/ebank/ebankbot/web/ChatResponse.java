package com.ebank.ebankbot.web;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Reponse de l'agent IA (POST et GET /api/chat).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Reponse de l'agent IA E-Bank")
public class ChatResponse {

    @Schema(description = "Reponse generee par l'agent IA", example = "Voici les clients de la banque : ...")
    private String answer;

    public static ChatResponse of(String answer) {
        return ChatResponse.builder().answer(answer).build();
    }
}
