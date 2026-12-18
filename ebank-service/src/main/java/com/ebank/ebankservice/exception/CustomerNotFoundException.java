package com.ebank.ebankservice.exception;

/**
 * Levee lorsque le client reference par un compte n'existe pas dans customer-service.
 */
public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(Long customerId) {
        super("Client introuvable dans customer-service avec l'identifiant : " + customerId);
    }
}
