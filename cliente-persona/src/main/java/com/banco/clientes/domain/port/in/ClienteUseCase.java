package com.banco.clientes.domain.port.in;

import com.banco.clientes.domain.model.Cliente;

import java.util.List;

public interface ClienteUseCase {
    Cliente crear(Cliente cliente);

    Cliente obtener(Long clienteId);

    List<Cliente> listar();

    Cliente actualizar(Long clienteId, Cliente cambios);

    void eliminar(Long clienteId);

    Cliente cambiarEstado(Long clienteId, boolean estado);
}
