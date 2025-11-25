package com.biblioteca.loan_service.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoanRequest {
    
    @NotBlank(message = "El ISBN es obligatorio")
    private String isbn;
    
    // Opcional: Si es Staff, puede especificar para quién es el préstamo
    private String username; 
    
    // 🆕 NUEVO CAMPO: Duración del préstamo en días
    private Integer days;
}