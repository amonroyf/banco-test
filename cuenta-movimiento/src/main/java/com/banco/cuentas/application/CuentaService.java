package com.banco.cuentas.application;

import com.banco.cuentas.domain.exception.BusinessException;
import com.banco.cuentas.domain.exception.ClienteSnapshotNotFoundException;
import com.banco.cuentas.domain.exception.CuentaNotFoundException;
import com.banco.cuentas.domain.model.Cuenta;
import com.banco.cuentas.domain.port.in.CuentaUseCase;
import com.banco.cuentas.domain.port.out.ClienteSnapshotRepositoryPort;
import com.banco.cuentas.domain.port.out.CuentaRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CuentaService implements CuentaUseCase {

    private final CuentaRepositoryPort cuentaRepo;
    private final ClienteSnapshotRepositoryPort snapshotRepo;

    @Override
    @Transactional
    public Cuenta crear(Cuenta cuenta) {
        if (cuenta.getNumeroCuenta() == null)
            throw new IllegalArgumentException("El numeroCuenta es obligatorio");
        if (cuenta.getTipoCuenta() == null)
            throw new IllegalArgumentException("El tipoCuenta es obligatorio");
        if (cuenta.getSaldoInicial() == null)
            throw new IllegalArgumentException("El saldoInicial es obligatorio");
        if (cuenta.getClienteId() == null)
            throw new IllegalArgumentException("El clienteId es obligatorio");
        if (cuentaRepo.existsByNumero(cuenta.getNumeroCuenta()))
            throw new BusinessException("La cuenta ya existe");
        snapshotRepo.findById(cuenta.getClienteId())
                .orElseThrow(() -> new ClienteSnapshotNotFoundException(cuenta.getClienteId()));

        // saldoActual es el saldo operativo de la cuenta. Empieza igual al saldo inicial.
        cuenta.setSaldoActual(cuenta.getSaldoInicial());
        if (cuenta.getEstado() == null) cuenta.setEstado(Boolean.TRUE);
        return cuentaRepo.save(cuenta);
    }

    @Override
    @Transactional(readOnly = true)
    public Cuenta obtener(Long numeroCuenta) {
        return cuentaRepo.findByNumero(numeroCuenta)
                .orElseThrow(() -> new CuentaNotFoundException(numeroCuenta));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Cuenta> listar(Long clienteId) {
        if (clienteId == null) return cuentaRepo.findAll();
        return cuentaRepo.findByClienteId(clienteId);
    }

    @Override
    @Transactional
    public Cuenta actualizar(Long numeroCuenta, Cuenta cambios) {
        Cuenta actual = obtener(numeroCuenta);
        if (cambios.getTipoCuenta() == null)
            throw new IllegalArgumentException("El tipoCuenta es obligatorio");
        if (cambios.getSaldoInicial() == null)
            throw new IllegalArgumentException("El saldoInicial es obligatorio");
        if (cambios.getClienteId() == null)
            throw new IllegalArgumentException("El clienteId es obligatorio");

        snapshotRepo.findById(cambios.getClienteId())
                .orElseThrow(() -> new ClienteSnapshotNotFoundException(cambios.getClienteId()));

        actual.setTipoCuenta(cambios.getTipoCuenta());
        actual.setSaldoInicial(cambios.getSaldoInicial());
        actual.setEstado(cambios.getEstado() != null ? cambios.getEstado() : actual.getEstado());
        actual.setClienteId(cambios.getClienteId());
        return cuentaRepo.save(actual);
    }

    @Override
    @Transactional
    public Cuenta cambiarEstado(Long numeroCuenta, boolean estado) {
        Cuenta cuenta = obtener(numeroCuenta);
        cuenta.setEstado(estado);
        return cuentaRepo.save(cuenta);
    }

}
