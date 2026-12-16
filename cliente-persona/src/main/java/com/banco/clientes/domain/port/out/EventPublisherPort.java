package com.banco.clientes.domain.port.out;

import com.banco.clientes.domain.model.Cliente;

public interface EventPublisherPort {
    void publicarClienteCreado(Cliente c);

    void publicarClienteActualizado(Cliente c);

    void publicarClienteEliminado(Long clienteId);
}
