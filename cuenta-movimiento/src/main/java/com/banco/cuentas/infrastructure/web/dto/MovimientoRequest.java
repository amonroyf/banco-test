package com.banco.cuentas.infrastructure.web.dto;

import com.banco.cuentas.domain.model.TipoMovimiento;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record MovimientoRequest(
        @NotNull Long numeroCuenta,
        @NotNull TipoMovimiento tipoMovimiento,
        @NotNull BigDecimal valor) {
}
