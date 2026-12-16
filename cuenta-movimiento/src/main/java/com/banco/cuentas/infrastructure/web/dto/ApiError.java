package com.banco.cuentas.infrastructure.web.dto;

import java.time.LocalDateTime;

public record ApiError(String code, String message, LocalDateTime timestamp) {
}
