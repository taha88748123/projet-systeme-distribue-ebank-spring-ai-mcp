package com.ebank.ebankservice.exception;

/**
 * Levee lorsqu'un compte bancaire recherche n'existe pas.
 */
public class AccountNotFoundException extends RuntimeException {

    public AccountNotFoundException(Long id) {
        super("Compte bancaire introuvable avec l'identifiant : " + id);
    }
}
