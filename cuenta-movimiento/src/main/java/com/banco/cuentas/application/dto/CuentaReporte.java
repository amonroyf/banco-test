package com.banco.cuentas.application.dto;

import java.math.BigDecimal;
import java.util.List;

public record CuentaReporte(Long numeroCuenta, String tipoCuenta,
                            BigDecimal saldoInicial, BigDecimal saldoActual,
                            Boolean estado, List<MovimientoReporte> movimientos) {
}
