package com.biblioteca.loan_service.dto;
import java.time.Instant;

import lombok.Data;

@Data
public class LoanResponse {
    private Long id;
    private String username;
    private String isbn;
    private Instant loanDate;
    private Instant dueDate;
    private boolean returned;
    private Instant returnDate;
}
