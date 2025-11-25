package com.biblioteca.book_service.dto;

import lombok.Data;

@Data
public class BookResponse {
    private String isbn;
    private String title;
    private Integer publicationYear;
    private Integer availableCopies;
    private String authorFullName; 
}