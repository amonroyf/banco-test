package com.banco.cuentas.infrastructure.persistence;

import com.banco.cuentas.domain.model.Movimiento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MovimientoJpaRepository extends JpaRepository<Movimiento, Long> {
    Optional<Movimiento> findByIdempotencyKey(String idempotencyKey);

    List<Movimiento> findByNumeroCuentaOrderByFechaAsc(Long numeroCuenta);

    List<Movimiento> findByNumeroCuentaAndFechaBetweenOrderByFechaAsc(
            Long numeroCuenta, LocalDateTime inicio, LocalDateTime fin);

    void deleteByNumeroCuenta(Long numeroCuenta);
}
