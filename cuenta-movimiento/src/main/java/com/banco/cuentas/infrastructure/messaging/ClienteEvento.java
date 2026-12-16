package com.banco.cuentas.infrastructure.messaging;

public record ClienteEvento(String tipo, Long clienteId, Long identificacion,
                            String nombre, Boolean estado) {
}
