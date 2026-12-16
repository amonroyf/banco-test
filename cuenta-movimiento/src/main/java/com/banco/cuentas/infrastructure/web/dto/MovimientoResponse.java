package com.banco.cuentas.infrastructure.web.dto;

import com.banco.cuentas.domain.model.Movimiento;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovimientoResponse(Long id, Long numeroCuenta, LocalDateTime fecha,
                                 String tipoMovimiento, BigDecimal valor,
                                 BigDecimal saldo) {

    public static MovimientoResponse from(Movimiento m) {
        return new MovimientoResponse(
                m.getId(),
                m.getNumeroCuenta(),
                m.getFecha(),
                m.getTipoMovimiento() != null ? m.getTipoMovimiento().name() : null,
                m.getValor(),
                m.getSaldo());
    }
}
