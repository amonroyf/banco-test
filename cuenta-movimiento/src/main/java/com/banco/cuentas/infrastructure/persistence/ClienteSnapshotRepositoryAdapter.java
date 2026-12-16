package com.banco.cuentas.infrastructure.persistence;

import com.banco.cuentas.domain.model.ClienteSnapshot;
import com.banco.cuentas.domain.port.out.ClienteSnapshotRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ClienteSnapshotRepositoryAdapter implements ClienteSnapshotRepositoryPort {

    private final ClienteSnapshotJpaRepository jpa;

    @Override
    public ClienteSnapshot save(ClienteSnapshot snapshot) {
        return jpa.save(snapshot);
    }

    @Override
    public Optional<ClienteSnapshot> findById(Long clienteId) {
        return jpa.findById(clienteId);
    }

    @Override
    public void deleteById(Long clienteId) {
        jpa.findById(clienteId).ifPresent(jpa::delete);
    }
}
