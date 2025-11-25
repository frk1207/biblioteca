package com.biblioteca.loan_service.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.loan_service.dto.LoanRequest;
import com.biblioteca.loan_service.dto.LoanResponse;
import com.biblioteca.loan_service.service.LoanService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/loans")
@RequiredArgsConstructor
public class LoanController {

    private final LoanService loanService;

    // CREAR PRÉSTAMO

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public Mono<ResponseEntity<LoanResponse>> createLoan(
            @Valid @RequestBody LoanRequest request, 
            Authentication authentication, 
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        
        String requesterUsername = authentication.getName(); 
        String targetUsername = request.getUsername(); 

        // Lógica de Seguridad:
        // Si el usuario del body es diferente al del token, verificamos si es STAFF.
        if (targetUsername != null && !targetUsername.equals(requesterUsername)) {
            boolean isStaff = authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .anyMatch(role -> role.equals("ROLE_ADMIN") || role.equals("ROLE_LIBRARIAN"));
            
            if (!isStaff) {
                return Mono.error(new RuntimeException("⛔ ACCESO DENEGADO: No puedes pedir préstamos para otros usuarios."));
            }
        }
        
        // Si todo está bien, pasamos el token (Bearer) al servicio para que llame al Book-Service
        return loanService.createLoan(requesterUsername, request, authorization)
                .map(resp -> ResponseEntity.status(HttpStatus.CREATED).body(resp));
    }

    // DEVOLVER PRÉSTAMO
    // Regla: Solo el personal (ADMIN o LIBRARIAN) puede recibir libros y marcar la devolución.
    // Un usuario normal debería ir físicamente a la biblioteca.
    @PostMapping("/{id}/return")
    @PreAuthorize("hasRole('ROLE_ADMIN') or hasRole('ROLE_LIBRARIAN')")
    public Mono<ResponseEntity<LoanResponse>> returnLoan(
            @PathVariable Long id, 
            Authentication authentication, 
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        
        String username = authentication.getName();
        return loanService.returnLoan(id, username, authorization)
                .map(ResponseEntity::ok);
    }

    // MIS PRÉSTAMOS
    // Cualquier usuario autenticado puede ver SU historial.
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public Flux<LoanResponse> myLoans(Authentication authentication) {
        String username = authentication.getName();
        return loanService.getLoansForUser(username);
    }

    // TODOS LOS PRÉSTAMOS (Reporte)
    // Solo para ADMIN o LIBRARIAN.
    @GetMapping
    @PreAuthorize("hasRole('ROLE_ADMIN') or hasRole('ROLE_LIBRARIAN')")
    public Flux<LoanResponse> allLoans() {
        return loanService.getAllLoans();
    }
}