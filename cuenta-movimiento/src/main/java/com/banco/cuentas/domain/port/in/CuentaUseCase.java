package com.banco.cuentas.domain.port.in;

import com.banco.cuentas.domain.model.Cuenta;

import java.util.List;

public interface CuentaUseCase {
    Cuenta crear(Cuenta cuenta);

    Cuenta obtener(Long numeroCuenta);

    List<Cuenta> listar(Long clienteId);

    Cuenta actualizar(Long numeroCuenta, Cuenta cambios);

    Cuenta cambiarEstado(Long numeroCuenta, boolean estado);
}
