package com.banco.clientes.infrastructure.persistence;

import com.banco.clientes.domain.model.Cliente;
import com.banco.clientes.domain.port.out.ClienteRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ClienteRepositoryAdapter implements ClienteRepositoryPort {

    private final ClienteJpaRepository jpa;

    @Override
    public Cliente save(Cliente c) {
        return jpa.save(c);
    }

    @Override
    public Optional<Cliente> findById(Long id) {
        return jpa.findByClienteId(id);
    }

    @Override
    public List<Cliente> findAll() {
        return jpa.findAll();
    }

    @Override
    public boolean existsById(Long id) {
        return jpa.existsByClienteId(id);
    }

    @Override
    public void deleteById(Long id) {
        jpa.findByClienteId(id).ifPresent(jpa::delete);
    }
}
