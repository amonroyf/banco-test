package com.banco.clientes.infrastructure.persistence;

import com.banco.clientes.domain.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClienteJpaRepository extends JpaRepository<Cliente, Long> {
    Optional<Cliente> findByClienteId(Long clienteId);

    boolean existsByClienteId(Long clienteId);
}
