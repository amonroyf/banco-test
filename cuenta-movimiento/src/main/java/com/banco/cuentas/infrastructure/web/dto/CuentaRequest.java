package com.banco.cuentas.infrastructure.web.dto;

import com.banco.cuentas.domain.model.TipoCuenta;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CuentaRequest(
        Long numeroCuenta,
        @NotNull TipoCuenta tipoCuenta,
        @NotNull BigDecimal saldoInicial,
        Boolean estado,
        @NotNull Long clienteId) {
}
