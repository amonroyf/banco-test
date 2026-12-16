package com.banco.cuentas.domain.port.in;

import com.banco.cuentas.application.dto.ReporteResponse;

import java.time.LocalDate;

public interface ReporteUseCase {
    ReporteResponse generar(LocalDate inicio, LocalDate fin, Long clienteId);
}
