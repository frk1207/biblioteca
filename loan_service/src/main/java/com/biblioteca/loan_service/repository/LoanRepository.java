package com.biblioteca.loan_service.repository;

import java.time.Instant;

import org.springframework.data.r2dbc.repository.R2dbcRepository;

import com.biblioteca.loan_service.model.Loan;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface LoanRepository extends R2dbcRepository<Loan, Long> {
    
    Flux<Loan> findByUsername(String username);
    
    Mono<Boolean> existsByUsernameAndIsbnAndReturnedFalse(String username, String isbn);

        Flux<Loan> findByReturnedFalseAndDueDateBefore(Instant now);

}