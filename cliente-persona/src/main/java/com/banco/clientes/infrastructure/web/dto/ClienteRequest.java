package com.banco.clientes.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ClienteRequest(
        @NotNull Long identificacion,
        @NotNull Long clienteId,
        @NotBlank String nombre,
        String genero,
        Integer edad,
        String direccion,
        String telefono,
        @NotBlank String contrasena,
        @NotNull Boolean estado) {
}
