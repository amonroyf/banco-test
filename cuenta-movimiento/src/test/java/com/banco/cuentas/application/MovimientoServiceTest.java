package com.banco.cuentas.application;

import com.banco.cuentas.domain.exception.SaldoNoDisponibleException;
import com.banco.cuentas.domain.model.Cuenta;
import com.banco.cuentas.domain.model.Movimiento;
import com.banco.cuentas.domain.model.TipoCuenta;
import com.banco.cuentas.domain.model.TipoMovimiento;
import com.banco.cuentas.domain.port.out.CuentaRepositoryPort;
import com.banco.cuentas.domain.port.out.MovimientoRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovimientoServiceTest {

    @Mock
    CuentaRepositoryPort cuentaRepo;
    @Mock
    MovimientoRepositoryPort movRepo;
    @InjectMocks
    MovimientoService service;

    private Cuenta cuentaConSaldo(String saldo) {
        Cuenta c = new Cuenta();
        c.setNumeroCuenta(478758L);
        c.setTipoCuenta(TipoCuenta.AHORRO);
        c.setSaldoInicial(new BigDecimal(saldo));
        c.setSaldoActual(new BigDecimal(saldo));
        c.setEstado(true);
        c.setClienteId(1L);
        return c;
    }

    private void prepararGuardado() {
        when(movRepo.save(any(Movimiento.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void deposito_aumentaSaldoYRegistraMovimientoPositivo() {
        Cuenta cuenta = cuentaConSaldo("100");
        when(cuentaRepo.findByNumero(478758L)).thenReturn(Optional.of(cuenta));
        prepararGuardado();

        Movimiento mov = service.registrar(478758L, TipoMovimiento.DEPOSITO, new BigDecimal("600"), null);

        assertEquals(0, new BigDecimal("700").compareTo(cuenta.getSaldoActual()));
        assertEquals(0, new BigDecimal("700").compareTo(mov.getSaldo()));
        assertEquals(0, new BigDecimal("600").compareTo(mov.getValor()));
        verify(cuentaRepo).save(cuenta);
    }

    @Test
    void retiro_disminuyeSaldoYRegistraMovimientoNegativo() {
        Cuenta cuenta = cuentaConSaldo("2000");
        when(cuentaRepo.findByNumero(478758L)).thenReturn(Optional.of(cuenta));
        prepararGuardado();

        Movimiento mov = service.registrar(478758L, TipoMovimiento.RETIRO, new BigDecimal("575"), null);

        assertEquals(0, new BigDecimal("1425").compareTo(cuenta.getSaldoActual()));
        assertEquals(0, new BigDecimal("-575").compareTo(mov.getValor()));
        assertEquals(0, new BigDecimal("1425").compareTo(mov.getSaldo()));
    }

    @Test
    void retiroIgualAlSaldo_dejaSaldoEnCero() {
        Cuenta cuenta = cuentaConSaldo("540");
        when(cuentaRepo.findByNumero(478758L)).thenReturn(Optional.of(cuenta));
        prepararGuardado();

        Movimiento mov = service.registrar(478758L, TipoMovimiento.RETIRO, new BigDecimal("540"), null);

        assertEquals(0, BigDecimal.ZERO.compareTo(mov.getSaldo()));
        assertEquals(0, BigDecimal.ZERO.compareTo(cuenta.getSaldoActual()));
    }

    @Test
    void retiroMayorAlSaldo_lanzaSaldoNoDisponible() {
        Cuenta cuenta = cuentaConSaldo("0");
        when(cuentaRepo.findByNumero(478758L)).thenReturn(Optional.of(cuenta));

        assertThrows(SaldoNoDisponibleException.class,
                () -> service.registrar(478758L, TipoMovimiento.RETIRO, new BigDecimal("10"), null));

        verify(cuentaRepo, never()).save(any());
        verify(movRepo, never()).save(any());
    }
}
