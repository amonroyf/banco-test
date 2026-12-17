package com.banco.cuentas.infrastructure.web;

import com.banco.cuentas.domain.exception.BusinessException;
import com.banco.cuentas.domain.exception.ClienteSnapshotNotFoundException;
import com.banco.cuentas.domain.exception.CuentaNotFoundException;
import com.banco.cuentas.domain.exception.IdempotencyKeyReusedException;
import com.banco.cuentas.domain.exception.MovimientoNotFoundException;
import com.banco.cuentas.domain.exception.SaldoNoDisponibleException;
import com.banco.cuentas.infrastructure.web.dto.ApiError;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(SaldoNoDisponibleException.class)
    public ResponseEntity<ApiError> saldo(SaldoNoDisponibleException ex) {
        return error(HttpStatus.BAD_REQUEST, "SALDO_NO_DISPONIBLE", ex.getMessage());
    }

    @ExceptionHandler(CuentaNotFoundException.class)
    public ResponseEntity<ApiError> cuenta(CuentaNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "CUENTA_NO_ENCONTRADA", ex.getMessage());
    }

    @ExceptionHandler(MovimientoNotFoundException.class)
    public ResponseEntity<ApiError> movimiento(MovimientoNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "MOVIMIENTO_NO_ENCONTRADO", ex.getMessage());
    }

    @ExceptionHandler(ClienteSnapshotNotFoundException.class)
    public ResponseEntity<ApiError> snapshot(ClienteSnapshotNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "CLIENTE_NO_SINCRONIZADO", ex.getMessage());
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> business(BusinessException ex) {
        return error(HttpStatus.BAD_REQUEST, "REGLA_NEGOCIO", ex.getMessage());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiError> conflicto(OptimisticLockingFailureException ex) {
        return error(HttpStatus.CONFLICT, "CONFLICTO_CONCURRENCIA",
                "La cuenta fue modificada por otra transacción; reintente");
    }

    @ExceptionHandler(IdempotencyKeyReusedException.class)
    public ResponseEntity<ApiError> idempotencia(IdempotencyKeyReusedException ex) {
        return error(HttpStatus.CONFLICT, "IDEMPOTENCIA_DUPLICADA", ex.getMessage());
    }

    // Carrera entre dos requests con la misma Idempotency-Key: el UNIQUE de la
    // tabla movimiento rechaza el segundo al hacer commit.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> integridad(DataIntegrityViolationException ex) {
        return error(HttpStatus.CONFLICT, "IDEMPOTENCIA_DUPLICADA",
                "Movimiento duplicado: la Idempotency-Key ya fue usada");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> tipoInvalido(MethodArgumentTypeMismatchException ex) {
        return error(HttpStatus.BAD_REQUEST, "ARGUMENTO_INVALIDO",
                "Valor inválido para " + ex.getName() + ": " + ex.getValue());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validacion(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, "VALIDACION", msg);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> illegal(IllegalArgumentException ex) {
        return error(HttpStatus.BAD_REQUEST, "ARGUMENTO_INVALIDO", ex.getMessage());
    }

    private ResponseEntity<ApiError> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ApiError(code, message, LocalDateTime.now()));
    }
}
