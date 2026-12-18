package com.ebank.ebankbot.agents;

/**
 * Levee lorsqu'une question est posee a l'agent IA alors que la cle OpenAI n'est pas configuree.
 */
public class OpenAiNotConfiguredException extends RuntimeException {

    public OpenAiNotConfiguredException(String message) {
        super(message);
    }
}
