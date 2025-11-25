package com.biblioteca.loan_service.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Table("loans") 
@NoArgsConstructor
public class Loan {
    
    @Id
    private Long id;

    @Column("username")
    private String username;

    @Column("isbn")
    private String isbn;

    @Column("loan_date")
    private Instant loanDate;

    @Column("due_date")
    private Instant dueDate;

    @Column("returned")
    private boolean returned = false;

    @Column("return_date")
    private Instant returnDate;
}