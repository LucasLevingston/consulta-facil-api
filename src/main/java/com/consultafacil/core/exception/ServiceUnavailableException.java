package com.consultafacil.core.exception;

/** A feature that depends on an external service which is not configured in this environment. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }
}
