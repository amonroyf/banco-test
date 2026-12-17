package com.banco.cuentas.infrastructure.persistence;

import com.banco.cuentas.domain.model.Movimiento;
import com.banco.cuentas.domain.port.out.MovimientoRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class MovimientoRepositoryAdapter implements MovimientoRepositoryPort {

    private final MovimientoJpaRepository jpa;

    @Override
    public Movimiento save(Movimiento movimiento) {
        return jpa.save(movimiento);
    }

    @Override
    public Optional<Movimiento> findById(Long id) {
        return jpa.findById(id);
    }

    @Override
    public Optional<Movimiento> findByIdempotencyKey(String idempotencyKey) {
        return jpa.findByIdempotencyKey(idempotencyKey);
    }

    @Override
    public List<Movimiento> findAll() {
        return jpa.findAll();
    }

    @Override
    public List<Movimiento> findByNumeroCuenta(Long numeroCuenta) {
        return jpa.findByNumeroCuentaOrderByFechaAsc(numeroCuenta);
    }

    @Override
    public List<Movimiento> findByNumeroCuentaAndFechaBetween(Long numeroCuenta,
                                                             LocalDateTime inicio,
                                                             LocalDateTime fin) {
        return jpa.findByNumeroCuentaAndFechaBetweenOrderByFechaAsc(numeroCuenta, inicio, fin);
    }

    @Override
    public void deleteByNumeroCuenta(Long numeroCuenta) {
        jpa.deleteByNumeroCuenta(numeroCuenta);
    }
}
