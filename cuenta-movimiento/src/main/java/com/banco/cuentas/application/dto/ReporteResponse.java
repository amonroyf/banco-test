package com.banco.cuentas.application.dto;

import java.time.LocalDate;
import java.util.List;

public record ReporteResponse(Long clienteId, String cliente,
                              LocalDate fechaInicio, LocalDate fechaFin,
                              List<CuentaReporte> cuentas) {
}
