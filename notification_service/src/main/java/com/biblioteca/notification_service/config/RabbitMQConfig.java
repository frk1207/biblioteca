package com.biblioteca.notification_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // Nombres de la infraestructura
    public static final String QUEUE_NAME = "loan.notification.queue";
    public static final String EXCHANGE_NAME = "loan.notification.exchange";
    public static final String ROUTING_KEY = "loan.created";

    // Crear la Cola (Queue)
    @Bean
    public Queue queue() {
        return new Queue(QUEUE_NAME, true);
    }

    // Crear el Exchange (El distribuidor)
    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE_NAME);
    }

    // Unir Cola y Exchange (Binding)
    @Bean
    public Binding binding(Queue queue, TopicExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(ROUTING_KEY);
    }

    // Convertidor de Mensajes (Para enviar/recibir JSON automáticamente)
    @Bean
    public MessageConverter converter() {
        return new Jackson2JsonMessageConverter();
    }
}