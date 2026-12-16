package com.banco.cuentas.domain.port.out;

import com.banco.cuentas.domain.model.Cuenta;

import java.util.List;
import java.util.Optional;

public interface CuentaRepositoryPort {
    Cuenta save(Cuenta cuenta);

    Optional<Cuenta> findByNumero(Long numeroCuenta);

    List<Cuenta> findAll();

    List<Cuenta> findByClienteId(Long clienteId);

    boolean existsByNumero(Long numeroCuenta);

    void delete(Cuenta cuenta);
}
