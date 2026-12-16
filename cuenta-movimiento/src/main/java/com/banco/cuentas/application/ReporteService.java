package com.banco.cuentas.application;

import com.banco.cuentas.application.dto.CuentaReporte;
import com.banco.cuentas.application.dto.MovimientoReporte;
import com.banco.cuentas.application.dto.ReporteResponse;
import com.banco.cuentas.domain.exception.ClienteSnapshotNotFoundException;
import com.banco.cuentas.domain.model.ClienteSnapshot;
import com.banco.cuentas.domain.model.Cuenta;
import com.banco.cuentas.domain.port.in.ReporteUseCase;
import com.banco.cuentas.domain.port.out.ClienteSnapshotRepositoryPort;
import com.banco.cuentas.domain.port.out.CuentaRepositoryPort;
import com.banco.cuentas.domain.port.out.MovimientoRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReporteService implements ReporteUseCase {

    private final ClienteSnapshotRepositoryPort snapshotRepo;
    private final CuentaRepositoryPort cuentaRepo;
    private final MovimientoRepositoryPort movRepo;

    @Override
    @Transactional(readOnly = true)
    public ReporteResponse generar(LocalDate inicio, LocalDate fin, Long clienteId) {
        if (inicio == null || fin == null)
            throw new IllegalArgumentException("fechaInicio y fechaFin son obligatorias");
        if (inicio.isAfter(fin))
            throw new IllegalArgumentException("La fechaInicio no puede ser posterior a la fechaFin");

        ClienteSnapshot cli = snapshotRepo.findById(clienteId)
                .orElseThrow(() -> new ClienteSnapshotNotFoundException(clienteId));

        List<CuentaReporte> cuentas = cuentaRepo.findByClienteId(clienteId).stream()
                .map(c -> aCuentaReporte(c, inicio, fin))
                .toList();

        return new ReporteResponse(cli.getClienteId(), cli.getNombre(),
                inicio, fin, cuentas);
    }

    private CuentaReporte aCuentaReporte(Cuenta c, LocalDate inicio, LocalDate fin) {
        List<MovimientoReporte> movs = movRepo
                .findByNumeroCuentaAndFechaBetween(
                        c.getNumeroCuenta(), inicio.atStartOfDay(), fin.atTime(23, 59, 59))
                .stream()
                .map(m -> new MovimientoReporte(
                        m.getFecha(), m.getTipoMovimiento().name(),
                        m.getValor(), m.getSaldo()))
                .toList();
        return new CuentaReporte(
                c.getNumeroCuenta(), c.getTipoCuenta().name(),
                c.getSaldoInicial(), c.getSaldoActual(), c.getEstado(), movs);
    }
}
