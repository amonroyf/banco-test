package com.banco.cuentas.infrastructure.web.dto;

import com.banco.cuentas.domain.model.Cuenta;

import java.math.BigDecimal;

public record CuentaResponse(Long numeroCuenta, String tipoCuenta,
                             BigDecimal saldoInicial, BigDecimal saldoActual,
                             Boolean estado, Long clienteId) {

    public static CuentaResponse from(Cuenta c) {
        return new CuentaResponse(
                c.getNumeroCuenta(),
                c.getTipoCuenta() != null ? c.getTipoCuenta().name() : null,
                c.getSaldoInicial(),
                c.getSaldoActual(),
                c.getEstado(),
                c.getClienteId());
    }
}
