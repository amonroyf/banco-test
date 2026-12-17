package com.banco.cuentas.infrastructure.web;

import com.banco.cuentas.domain.port.in.MovimientoUseCase;
import com.banco.cuentas.infrastructure.web.dto.MovimientoRequest;
import com.banco.cuentas.infrastructure.web.dto.MovimientoResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/movimientos")
@RequiredArgsConstructor
public class MovimientoController {

    private final MovimientoUseCase service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoResponse crear(@Valid @RequestBody MovimientoRequest r,
                                    @RequestHeader(value = "Idempotency-Key", required = false)
                                    String idempotencyKey) {
        return MovimientoResponse.from(
                service.registrar(r.numeroCuenta(), r.tipoMovimiento(), r.valor(), idempotencyKey));
    }

    @GetMapping
    public List<MovimientoResponse> listar(@RequestParam(required = false) Long numeroCuenta) {
        return service.listar(numeroCuenta).stream().map(MovimientoResponse::from).toList();
    }

    @GetMapping("/{id}")
    public MovimientoResponse obtener(@PathVariable Long id) {
        return MovimientoResponse.from(service.obtener(id));
    }

    @PutMapping("/{id}")
    public MovimientoResponse actualizar(@PathVariable Long id,
                                         @Valid @RequestBody MovimientoRequest r) {
        return MovimientoResponse.from(
                service.actualizar(id, r.tipoMovimiento(), r.valor()));
    }
}
