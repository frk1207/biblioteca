package com.biblioteca.book_service.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import lombok.Data;

@Data
@Table("authors")
public class Author {
    
    @Id
    private Long id;
    
    private String firstName;
    private String lastName;
}