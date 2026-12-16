package com.banco.clientes.infrastructure.messaging;

import com.banco.clientes.domain.model.Cliente;
import com.banco.clientes.domain.port.out.EventPublisherPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RabbitEventPublisher implements EventPublisherPort {

    private final RabbitTemplate rabbit;

    @Override
    public void publicarClienteCreado(Cliente c) {
        send("cliente.creado", toEvent("creado", c));
    }

    @Override
    public void publicarClienteActualizado(Cliente c) {
        send("cliente.actualizado", toEvent("actualizado", c));
    }

    @Override
    public void publicarClienteEliminado(Long id) {
        send("cliente.eliminado", new ClienteEvento("eliminado", id, null, null, null));
    }

    private void send(String routingKey, ClienteEvento evento) {
        try {
            rabbit.convertAndSend(RabbitConfig.EXCHANGE, routingKey, evento);
        } catch (AmqpException ex) {
            // Resiliencia: si el broker no está disponible, el CRUD sigue funcionando.
            log.warn("No se pudo publicar el evento {}: {}", routingKey, ex.getMessage());
        }
    }

    private ClienteEvento toEvent(String tipo, Cliente c) {
        return new ClienteEvento(tipo, c.getClienteId(), c.getIdentificacion(),
                c.getNombre(), c.getEstado());
    }
}
