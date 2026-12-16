package com.banco.cuentas.infrastructure.web;

import com.banco.cuentas.domain.exception.BusinessException;
import com.banco.cuentas.domain.exception.ClienteSnapshotNotFoundException;
import com.banco.cuentas.domain.exception.CuentaNotFoundException;
import com.banco.cuentas.domain.exception.MovimientoNotFoundException;
import com.banco.cuentas.domain.exception.SaldoNoDisponibleException;
import com.banco.cuentas.infrastructure.web.dto.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(SaldoNoDisponibleException.class)
    public ResponseEntity<ApiError> saldo(SaldoNoDisponibleException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiError("SALDO_NO_DISPONIBLE", "Saldo no disponible",
                        LocalDateTime.now()));
    }

    @ExceptionHandler(CuentaNotFoundException.class)
    public ResponseEntity<ApiError> cuenta(CuentaNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError("CUENTA_NO_ENCONTRADA", ex.getMessage(),
                        LocalDateTime.now()));
    }

    @ExceptionHandler(MovimientoNotFoundException.class)
    public ResponseEntity<ApiError> movimiento(MovimientoNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError("MOVIMIENTO_NO_ENCONTRADO", ex.getMessage(),
                        LocalDateTime.now()));
    }

    @ExceptionHandler(ClienteSnapshotNotFoundException.class)
    public ResponseEntity<ApiError> snapshot(ClienteSnapshotNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError("CLIENTE_NO_SINCRONIZADO", ex.getMessage(),
                        LocalDateTime.now()));
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> business(BusinessException ex) {
        return ResponseEntity.badRequest()
                .body(new ApiError("REGLA_NEGOCIO", ex.getMessage(), LocalDateTime.now()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validacion(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ResponseEntity.badRequest()
                .body(new ApiError("VALIDACION", msg, LocalDateTime.now()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> illegal(IllegalArgumentException ex) {
        return ResponseEntity.badRequest()
                .body(new ApiError("ARGUMENTO_INVALIDO", ex.getMessage(), LocalDateTime.now()));
    }
}
