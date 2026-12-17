package com.banco.cuentas.domain.port.in;

import com.banco.cuentas.domain.model.Movimiento;
import com.banco.cuentas.domain.model.TipoMovimiento;

import java.math.BigDecimal;
import java.util.List;

public interface MovimientoUseCase {
    Movimiento registrar(Long numeroCuenta, TipoMovimiento tipo, BigDecimal valor,
                         String idempotencyKey);

    Movimiento obtener(Long id);

    List<Movimiento> listar(Long numeroCuenta);

    Movimiento actualizar(Long id, TipoMovimiento tipo, BigDecimal valor);
}
