package com.banco.cuentas.infrastructure.messaging;

import com.banco.cuentas.domain.model.ClienteSnapshot;
import com.banco.cuentas.domain.model.Cuenta;
import com.banco.cuentas.domain.port.out.ClienteSnapshotRepositoryPort;
import com.banco.cuentas.domain.port.out.CuentaRepositoryPort;
import com.banco.cuentas.domain.port.out.MovimientoRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class ClienteEventListener {

    private final ClienteSnapshotRepositoryPort snapshotRepo;
    private final CuentaRepositoryPort cuentaRepo;
    private final MovimientoRepositoryPort movRepo;

    @RabbitListener(queues = RabbitConfig.QUEUE)
    @Transactional
    public void onEvent(ClienteEvento evento) {
        if (evento == null || evento.clienteId() == null) return;

        if ("eliminado".equals(evento.tipo())) {
            // Política de borrado: al eliminar el cliente se eliminan en cascada
            // su snapshot, sus cuentas y los movimientos de esas cuentas.
            for (Cuenta cuenta : cuentaRepo.findByClienteId(evento.clienteId())) {
                movRepo.deleteByNumeroCuenta(cuenta.getNumeroCuenta());
                cuentaRepo.delete(cuenta);
            }
            snapshotRepo.deleteById(evento.clienteId());
            return;
        }

        ClienteSnapshot snap = snapshotRepo.findById(evento.clienteId())
                .orElseGet(ClienteSnapshot::new);
        snap.setClienteId(evento.clienteId());
        snap.setIdentificacion(evento.identificacion());
        snap.setNombre(evento.nombre());
        snap.setEstado(evento.estado());
        snap.setUpdatedAt(LocalDateTime.now());
        snapshotRepo.save(snap);
    }
}
