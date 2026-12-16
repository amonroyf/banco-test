package com.banco.clientes.infrastructure.web.dto;

import com.banco.clientes.domain.model.Cliente;

public record ClienteResponse(Long identificacion, Long clienteId, String nombre,
                              String genero, Integer edad, String direccion,
                              String telefono, Boolean estado) {

    public static ClienteResponse from(Cliente c) {
        return new ClienteResponse(c.getIdentificacion(), c.getClienteId(), c.getNombre(),
                c.getGenero(), c.getEdad(), c.getDireccion(), c.getTelefono(), c.getEstado());
    }
}
