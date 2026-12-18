package com.ebank.customerservice.exception;

/**
 * Levee lorsqu'un client recherche n'existe pas dans la base.
 */
public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(Long id) {
        super("Client introuvable avec l'identifiant : " + id);
    }

    public CustomerNotFoundException(String message) {
        super(message);
    }
}
