package com.banco.cuentas.application.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovimientoReporte(LocalDateTime fecha, String tipoMovimiento,
                                BigDecimal valor, BigDecimal saldo) {
}
