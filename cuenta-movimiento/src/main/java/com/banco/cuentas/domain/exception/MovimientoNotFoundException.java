package com.banco.cuentas.domain.exception;

public class MovimientoNotFoundException extends RuntimeException {
    public MovimientoNotFoundException(Long id) {
        super("Movimiento no encontrado: " + id);
    }
}
