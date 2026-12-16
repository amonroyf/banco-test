package com.banco.cuentas.infrastructure.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE    = "clientes.exchange";
    public static final String QUEUE       = "clientes.queue";
    public static final String ROUTING_KEY = "cliente.*";

    @Bean
    TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    Queue queue() {
        return new Queue(QUEUE);
    }

    @Bean
    Binding binding(Queue q, TopicExchange e) {
        return BindingBuilder.bind(q).to(e).with(ROUTING_KEY);
    }

    @Bean
    Jackson2JsonMessageConverter converter() {
        // El consumidor deserializa al tipo inferido del @RabbitListener,
        // sin depender del nombre de clase del publicador.
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}
