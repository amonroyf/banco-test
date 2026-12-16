package com.banco.cuentas.domain.exception;

public class ClienteSnapshotNotFoundException extends RuntimeException {
    public ClienteSnapshotNotFoundException(Long id) {
        super("Cliente no sincronizado localmente: " + id);
    }
}
