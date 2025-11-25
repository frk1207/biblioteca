package com.biblioteca.loan_service.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled; // 👈 Importante para las notificaciones de mora
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.loan_service.config.RabbitMQConfig;
import com.biblioteca.loan_service.dto.LoanNotificationEvent;
import com.biblioteca.loan_service.dto.LoanRequest;
import com.biblioteca.loan_service.dto.LoanResponse;
import com.biblioteca.loan_service.model.Loan;
import com.biblioteca.loan_service.repository.LoanRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoanService {

    private final LoanRepository loanRepository;
    private final BookServiceClient bookClient;
    private final RabbitTemplate rabbitTemplate; 

    private static final int DEFAULT_LOAN_DAYS = 14; // Días por defecto si no se especifican

    // ----------------------------------------------------
    // ⏰ CRON JOB: NOTIFICACIÓN DE MORA
    // ----------------------------------------------------
    // Se ejecuta cada 60 segundos para pruebas (cambiar a "0 0 0 * * ?" para diario)
    @Scheduled(cron = "0/60 * * * * ?") 
    public void checkOverdueLoans() {
        log.info("⏰ Buscando préstamos vencidos...");
        
        loanRepository.findByReturnedFalseAndDueDateBefore(Instant.now())
            .flatMap(overdueLoan -> {
                return Mono.fromRunnable(() -> {
                    try {
                        LoanNotificationEvent event = new LoanNotificationEvent(
                            overdueLoan.getUsername(),
                            overdueLoan.getIsbn(),
                            "usuario@email.com",
                            "⚠️ ALERTA: Tu préstamo ha vencido. Por favor devuélvelo."
                        );
                        
                        rabbitTemplate.convertAndSend(
                            RabbitMQConfig.EXCHANGE_NAME,
                            RabbitMQConfig.ROUTING_KEY,
                            event
                        );
                        log.info("📨 Notificación de mora enviada para: {}", overdueLoan.getUsername());
                    } catch (Exception e) {
                        log.error("Error enviando mora", e);
                    }
                })
                .subscribeOn(Schedulers.boundedElastic())
                .thenReturn(overdueLoan);
            })
            .subscribe(); // ¡Importante! Sin .subscribe() el flujo reactivo no arranca
    }

    // ----------------------------------------------------
    // MÉTODOS CRUD
    // ----------------------------------------------------

    @Transactional
    public Mono<LoanResponse> createLoan(String requesterUsername, LoanRequest request, String bearerToken) {
        String targetUsername = request.getUsername() == null ? requesterUsername : request.getUsername();

        return loanRepository.existsByUsernameAndIsbnAndReturnedFalse(targetUsername, request.getIsbn())
            .flatMap(exists -> {
                if (exists) return Mono.error(new RuntimeException("El usuario ya tiene un préstamo activo para ese ISBN."));
                
                return bookClient.checkAvailable(bearerToken, request.getIsbn())
                    .flatMap(available -> {
                        if (!available) return Mono.error(new RuntimeException("No hay ejemplares disponibles."));
                        
                        return bookClient.changeStock(bearerToken, request.getIsbn(), -1)
                            .then(Mono.defer(() -> {
                                Loan loan = new Loan();
                                loan.setUsername(targetUsername);
                                loan.setIsbn(request.getIsbn());
                                loan.setLoanDate(Instant.now());
                                
                                // 🆕 LÓGICA DE FECHA DINÁMICA
                                // Si el request trae días válidos (>0), úsalos. Si no, usa el defecto (14).
                                int days = (request.getDays() != null && request.getDays() > 0) 
                                            ? request.getDays() 
                                            : DEFAULT_LOAN_DAYS;
                                
                                loan.setDueDate(Instant.now().plus(days, ChronoUnit.DAYS));
                                loan.setReturned(false);
                                
                                return loanRepository.save(loan);
                            }));
                    });
            })
            .flatMap(savedLoan -> {
                return Mono.fromRunnable(() -> {
                    try {
                        LoanNotificationEvent event = new LoanNotificationEvent(
                            savedLoan.getUsername(),
                            savedLoan.getIsbn(),
                            "usuario@email.com", 
                            "¡Tu préstamo ha sido registrado exitosamente! Vence el: " + savedLoan.getDueDate()
                        );
                        
                        rabbitTemplate.convertAndSend(
                            RabbitMQConfig.EXCHANGE_NAME,
                            RabbitMQConfig.ROUTING_KEY,
                            event
                        );
                        log.info("📤 Notificación enviada a RabbitMQ para: {}", savedLoan.getUsername());
                    } catch (Exception e) {
                        log.error("❌ Error enviando notificación a RabbitMQ", e);
                    }
                })
                .subscribeOn(Schedulers.boundedElastic()) 
                .thenReturn(savedLoan); 
            })
            .map(this::mapToResponse);
    }

    @Transactional
    public Mono<LoanResponse> returnLoan(Long loanId, String actorUsername, String bearerToken) {
        return loanRepository.findById(loanId)
            .switchIfEmpty(Mono.error(new RuntimeException("Préstamo no encontrado")))
            .flatMap(loan -> {
                if (loan.isReturned()) return Mono.error(new RuntimeException("Préstamo ya fue devuelto."));
                
                loan.setReturned(true);
                loan.setReturnDate(Instant.now());
                
                return loanRepository.save(loan)
                    .flatMap(savedLoan -> 
                        bookClient.changeStock(bearerToken, savedLoan.getIsbn(), 1)
                        .thenReturn(savedLoan)
                    );
            })
            .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public Flux<LoanResponse> getLoansForUser(String username) {
        return loanRepository.findByUsername(username).map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public Flux<LoanResponse> getAllLoans() {
        return loanRepository.findAll().map(this::mapToResponse);
    }

    private LoanResponse mapToResponse(Loan loan) {
        LoanResponse r = new LoanResponse();
        r.setId(loan.getId());
        r.setUsername(loan.getUsername());
        r.setIsbn(loan.getIsbn());
        r.setLoanDate(loan.getLoanDate());
        r.setDueDate(loan.getDueDate());
        r.setReturned(loan.isReturned());
        r.setReturnDate(loan.getReturnDate());
        return r;
    }
}