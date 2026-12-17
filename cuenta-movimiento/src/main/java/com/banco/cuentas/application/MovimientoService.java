package com.banco.cuentas.application;

import com.banco.cuentas.domain.exception.CuentaNotFoundException;
import com.banco.cuentas.domain.exception.IdempotencyKeyReusedException;
import com.banco.cuentas.domain.exception.MovimientoNotFoundException;
import com.banco.cuentas.domain.exception.SaldoNoDisponibleException;
import com.banco.cuentas.domain.model.Cuenta;
import com.banco.cuentas.domain.model.Movimiento;
import com.banco.cuentas.domain.model.TipoMovimiento;
import com.banco.cuentas.domain.port.in.MovimientoUseCase;
import com.banco.cuentas.domain.port.out.CuentaRepositoryPort;
import com.banco.cuentas.domain.port.out.MovimientoRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MovimientoService implements MovimientoUseCase {

    private final CuentaRepositoryPort cuentaRepo;
    private final MovimientoRepositoryPort movRepo;

    @Override
    @Transactional
    public Movimiento registrar(Long numeroCuenta, TipoMovimiento tipo, BigDecimal valor,
                               String idempotencyKey) {
        validarDatos(tipo, valor);
        String key = (idempotencyKey == null || idempotencyKey.isBlank())
                ? null : idempotencyKey.trim();
        if (key != null && movRepo.findByIdempotencyKey(key).isPresent()) {
            throw new IdempotencyKeyReusedException(key);
        }
        Cuenta cuenta = buscarCuenta(numeroCuenta);

        BigDecimal abs = valor.abs();
        BigDecimal nuevoSaldo;

        if (tipo == TipoMovimiento.RETIRO) {
            if (cuenta.getSaldoActual().compareTo(abs) < 0) {
                throw new SaldoNoDisponibleException();          // F3
            }
            nuevoSaldo = cuenta.getSaldoActual().subtract(abs);
        } else {
            nuevoSaldo = cuenta.getSaldoActual().add(abs);
        }

        cuenta.setSaldoActual(nuevoSaldo);
        cuentaRepo.save(cuenta);

        Movimiento mov = new Movimiento();
        mov.setNumeroCuenta(numeroCuenta);
        mov.setFecha(LocalDateTime.now());
        mov.setTipoMovimiento(tipo);
        mov.setValor(firma(tipo, abs));                          // signo del movimiento
        mov.setSaldo(nuevoSaldo);
        mov.setIdempotencyKey(key);
        return movRepo.save(mov);
    }

    @Override
    @Transactional(readOnly = true)
    public Movimiento obtener(Long id) {
        return movRepo.findById(id)
                .orElseThrow(() -> new MovimientoNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Movimiento> listar(Long numeroCuenta) {
        if (numeroCuenta == null) return movRepo.findAll();
        return movRepo.findByNumeroCuenta(numeroCuenta);
    }

    @Override
    @Transactional
    public Movimiento actualizar(Long id, TipoMovimiento tipo, BigDecimal valor) {
        validarDatos(tipo, valor);
        Movimiento mov = movRepo.findById(id)
                .orElseThrow(() -> new MovimientoNotFoundException(id));
        Cuenta cuenta = buscarCuenta(mov.getNumeroCuenta());

        // Revertir el efecto del movimiento anterior y aplicar el nuevo.
        BigDecimal deltaAnterior = firma(mov.getTipoMovimiento(), mov.getValor().abs());
        BigDecimal saldoBase = cuenta.getSaldoActual().subtract(deltaAnterior);
        BigDecimal nuevoDelta = firma(tipo, valor.abs());
        BigDecimal nuevoSaldo = saldoBase.add(nuevoDelta);

        if (nuevoSaldo.compareTo(BigDecimal.ZERO) < 0) {
            throw new SaldoNoDisponibleException();
        }

        cuenta.setSaldoActual(nuevoSaldo);
        cuentaRepo.save(cuenta);

        mov.setTipoMovimiento(tipo);
        mov.setValor(nuevoDelta);
        mov.setSaldo(nuevoSaldo);
        return movRepo.save(mov);
    }

    private void validarDatos(TipoMovimiento tipo, BigDecimal valor) {
        if (tipo == null)
            throw new IllegalArgumentException("El tipoMovimiento es obligatorio");
        if (valor == null)
            throw new IllegalArgumentException("El valor es obligatorio");
    }

    private Cuenta buscarCuenta(Long numeroCuenta) {
        return cuentaRepo.findByNumero(numeroCuenta)
                .orElseThrow(() -> new CuentaNotFoundException(numeroCuenta));
    }

    private BigDecimal firma(TipoMovimiento tipo, BigDecimal abs) {
        return tipo == TipoMovimiento.RETIRO ? abs.negate() : abs;
    }
}
