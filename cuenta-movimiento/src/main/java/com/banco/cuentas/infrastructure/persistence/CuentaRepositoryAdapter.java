package com.banco.cuentas.infrastructure.persistence;

import com.banco.cuentas.domain.model.Cuenta;
import com.banco.cuentas.domain.port.out.CuentaRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CuentaRepositoryAdapter implements CuentaRepositoryPort {

    private final CuentaJpaRepository jpa;

    @Override
    public Cuenta save(Cuenta cuenta) {
        return jpa.save(cuenta);
    }

    @Override
    public Optional<Cuenta> findByNumero(Long numeroCuenta) {
        return jpa.findById(numeroCuenta);
    }

    @Override
    public List<Cuenta> findAll() {
        return jpa.findAll();
    }

    @Override
    public List<Cuenta> findByClienteId(Long clienteId) {
        return jpa.findByClienteId(clienteId);
    }

    @Override
    public boolean existsByNumero(Long numeroCuenta) {
        return jpa.existsByNumeroCuenta(numeroCuenta);
    }

    @Override
    public void delete(Cuenta cuenta) {
        jpa.delete(cuenta);
    }
}
