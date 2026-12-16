package com.banco.cuentas.infrastructure.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class ClienteEventoConverterTest {

    @Test
    void eventoPublicadoPorClientePersona_seDeserializaAlTipoLocal() {
        // Simula un mensaje real de cliente-persona: el __TypeId__ apunta a una clase
        // que no existe en este servicio.
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setHeader("__TypeId__", "com.banco.clientes.infrastructure.messaging.ClienteEvento");
        // El adaptador de @RabbitListener marca el tipo del parámetro como tipo inferido.
        props.setInferredArgumentType(ClienteEvento.class);

        String json = """
                {"tipo":"creado","clienteId":1,"identificacion":1700000001,
                 "nombre":"José Lema","estado":true}""";
        Message message = new Message(json.getBytes(StandardCharsets.UTF_8), props);

        Jackson2JsonMessageConverter consumer = new RabbitConfig().converter();
        Object result = consumer.fromMessage(message);

        ClienteEvento evento = assertInstanceOf(ClienteEvento.class, result);
        assertEquals("creado", evento.tipo());
        assertEquals(1L, evento.clienteId());
        assertEquals("José Lema", evento.nombre());
    }
}
