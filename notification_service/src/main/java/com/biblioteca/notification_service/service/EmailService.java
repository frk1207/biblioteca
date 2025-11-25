package com.biblioteca.notification_service.service;

import org.springframework.stereotype.Service;

import com.biblioteca.notification_service.dto.LoanNotificationEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmailService {


    public void sendLoanNotification(LoanNotificationEvent event) {
        // Aquí simulamos el envío de un correo electrónico
        log.info("📧 PREPARANDO ENVÍO DE CORREO...");
        log.info("--------------------------------------------------");
        log.info("PARA: Usuario [{}]", event.getUsername());
        log.info("ASUNTO: Préstamo Exitoso - {}", event.getIsbn());
        log.info("MENSAJE: {}", event.getMessage());
        log.info("--------------------------------------------------");
        
        // Simulación de latencia
        try { Thread.sleep(1000); } catch (InterruptedException e) {}
        
        log.info("✅ CORREO ENVIADO EXITOSAMENTE.");
    }
}