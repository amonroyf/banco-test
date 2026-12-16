package com.banco.clientes.domain.port.out;

import com.banco.clientes.domain.model.Cliente;

import java.util.List;
import java.util.Optional;

public interface ClienteRepositoryPort {
    Cliente save(Cliente c);

    Optional<Cliente> findById(Long clienteId);

    List<Cliente> findAll();

    void deleteById(Long clienteId);

    boolean existsById(Long clienteId);
}
