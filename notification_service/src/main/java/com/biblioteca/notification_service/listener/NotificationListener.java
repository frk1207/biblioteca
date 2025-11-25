package com.biblioteca.notification_service.listener;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.biblioteca.notification_service.config.RabbitMQConfig;
import com.biblioteca.notification_service.dto.LoanNotificationEvent;
import com.biblioteca.notification_service.service.EmailService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
@RequiredArgsConstructor
public class NotificationListener {

    private final EmailService emailService;

    // Escucha la cola definida en la configuración
    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void handleLoanNotification(LoanNotificationEvent event) {
        log.info("🐰 Mensaje recibido en RabbitMQ: {}", event);
        
        // Llamamos al servicio para enviar el correo
        emailService.sendLoanNotification(event);
    }
}