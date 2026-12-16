package com.banco.cuentas.domain.port.out;

import com.banco.cuentas.domain.model.ClienteSnapshot;

import java.util.Optional;

public interface ClienteSnapshotRepositoryPort {
    ClienteSnapshot save(ClienteSnapshot snapshot);

    Optional<ClienteSnapshot> findById(Long clienteId);

    void deleteById(Long clienteId);
}
