package com.banco.cuentas.infrastructure.web;

import com.banco.cuentas.domain.model.Cuenta;
import com.banco.cuentas.domain.port.in.CuentaUseCase;
import com.banco.cuentas.infrastructure.web.dto.CuentaRequest;
import com.banco.cuentas.infrastructure.web.dto.CuentaResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cuentas")
@RequiredArgsConstructor
public class CuentaController {

    private final CuentaUseCase service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CuentaResponse crear(@Valid @RequestBody CuentaRequest r) {
        return CuentaResponse.from(service.crear(toDomain(r)));
    }

    @GetMapping
    public List<CuentaResponse> listar(@RequestParam(required = false) Long clienteId) {
        return service.listar(clienteId).stream().map(CuentaResponse::from).toList();
    }

    @GetMapping("/{numeroCuenta}")
    public CuentaResponse obtener(@PathVariable Long numeroCuenta) {
        return CuentaResponse.from(service.obtener(numeroCuenta));
    }

    @PutMapping("/{numeroCuenta}")
    public CuentaResponse actualizar(@PathVariable Long numeroCuenta,
                                     @Valid @RequestBody CuentaRequest r) {
        return CuentaResponse.from(service.actualizar(numeroCuenta, toDomain(r)));
    }

    @PatchMapping("/{numeroCuenta}/estado")
    public CuentaResponse cambiarEstado(@PathVariable Long numeroCuenta,
                                        @RequestParam boolean estado) {
        return CuentaResponse.from(service.cambiarEstado(numeroCuenta, estado));
    }

    private Cuenta toDomain(CuentaRequest r) {
        Cuenta c = new Cuenta();
        c.setNumeroCuenta(r.numeroCuenta());
        c.setTipoCuenta(r.tipoCuenta());
        c.setSaldoInicial(r.saldoInicial());
        c.setEstado(r.estado());
        c.setClienteId(r.clienteId());
        return c;
    }
}
