package com.biblioteca.book_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class BookRequest {
    
    @NotBlank
    private String isbn;
    
    @NotBlank
    private String title;
    
    @NotNull
    @Positive
    private Integer publicationYear;
    
    @NotNull
    @Positive
    private Integer totalCopies;
    
    @NotNull
    private Long authorId;

    // 🆕 Nuevos campos opcionales para soportar las mejoras
    private String category;
    private String format; // "PHYSICAL" o "DIGITAL"
}