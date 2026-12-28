package com.consultafacil.core.exception;

/** Raised when the Mercado Pago API cannot return a payment, so the webhook must be answered non-2xx to be retried. */
public class MercadoPagoLookupException extends RuntimeException {
    public MercadoPagoLookupException(String message, Throwable cause) {
        super(message, cause);
    }
}
