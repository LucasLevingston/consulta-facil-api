package com.consultafacil.core.exception;

/** Raised when a Mercado Pago API call fails, so a webhook must be answered non-2xx to be retried. */
public class MercadoPagoLookupException extends RuntimeException {
    public MercadoPagoLookupException(String message, Throwable cause) {
        super(message, cause);
    }
}
