package com.banco.cuentas.infrastructure.persistence;

import com.banco.cuentas.domain.model.ClienteSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteSnapshotJpaRepository extends JpaRepository<ClienteSnapshot, Long> {
}
