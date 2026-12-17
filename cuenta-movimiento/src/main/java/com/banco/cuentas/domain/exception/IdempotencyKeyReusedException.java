package com.banco.cuentas.domain.exception;

public class IdempotencyKeyReusedException extends RuntimeException {
    public IdempotencyKeyReusedException(String key) {
        super("La Idempotency-Key '" + key + "' ya fue usada en otro movimiento");
    }
}
