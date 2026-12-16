package com.banco.cuentas.domain.exception;

public class CuentaNotFoundException extends RuntimeException {
    public CuentaNotFoundException(Long n) {
        super("Cuenta no encontrada: " + n);
    }
}
