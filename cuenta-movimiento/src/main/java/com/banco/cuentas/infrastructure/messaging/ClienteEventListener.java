package com.banco.cuentas.infrastructure.messaging;

import com.banco.cuentas.domain.model.ClienteSnapshot;
import com.banco.cuentas.domain.port.out.ClienteSnapshotRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class ClienteEventListener {

    private final ClienteSnapshotRepositoryPort snapshotRepo;

    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void onEvent(ClienteEvento evento) {
        if (evento == null || evento.clienteId() == null) return;

        if ("eliminado".equals(evento.tipo())) {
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
