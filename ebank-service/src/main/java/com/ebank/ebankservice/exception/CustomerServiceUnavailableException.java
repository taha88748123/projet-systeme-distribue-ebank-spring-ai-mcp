package com.ebank.ebankservice.exception;

/**
 * Levee lorsque le customer-service est indisponible (service arrete ou circuit ouvert)
 * lors d'une operation qui exige la verification du client (creation / modification de compte).
 */
public class CustomerServiceUnavailableException extends RuntimeException {

    public CustomerServiceUnavailableException(String message) {
        super(message);
    }

    public CustomerServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
