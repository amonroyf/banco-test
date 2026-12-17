package com.banco.cuentas.domain.port.out;

import com.banco.cuentas.domain.model.Movimiento;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MovimientoRepositoryPort {
    Movimiento save(Movimiento movimiento);

    Optional<Movimiento> findById(Long id);

    Optional<Movimiento> findByIdempotencyKey(String idempotencyKey);

    List<Movimiento> findAll();

    List<Movimiento> findByNumeroCuenta(Long numeroCuenta);

    List<Movimiento> findByNumeroCuentaAndFechaBetween(Long numeroCuenta,
                                                       LocalDateTime inicio,
                                                       LocalDateTime fin);

    void deleteByNumeroCuenta(Long numeroCuenta);
}
