package com.banco.cuentas.infrastructure.persistence;

import com.banco.cuentas.domain.model.Cuenta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CuentaJpaRepository extends JpaRepository<Cuenta, Long> {
    List<Cuenta> findByClienteId(Long clienteId);

    boolean existsByNumeroCuenta(Long numeroCuenta);
}
