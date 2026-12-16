package com.banco.cuentas.infrastructure.web;

import com.banco.cuentas.application.dto.ReporteResponse;
import com.banco.cuentas.domain.port.in.ReporteUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
public class ReporteController {

    private final ReporteUseCase service;

    @GetMapping
    public ReporteResponse reporte(
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate fechaInicio,
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate fechaFin,
            @RequestParam Long clienteId) {
        return service.generar(fechaInicio, fechaFin, clienteId);
    }
}
