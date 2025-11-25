package com.biblioteca.book_service.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Data;

@Data
@Table("books")
public class Book implements Persistable<String> {

    @Id
    private String isbn;
    
    private String title;
    private Integer publicationYear;
    
    // 🆕 Nuevo campo: Categoría (Ciencia Ficción, Terror...)
    private String category; 
    
    // 🆕 Nuevo campo: Formato (PHYSICAL, DIGITAL)
    private String format; 
    
    private Integer totalCopies;
    private Integer availableCopies;

    @Column("author_id")
    private Long authorId;

    // --- Lógica R2DBC ---
    @Transient
    @JsonIgnore
    private boolean newBook = false;

    @Override
    public String getId() { return isbn; }

    @Override
    public boolean isNew() { return newBook || isbn == null; }
    
    public void setIsNew(boolean value) { this.newBook = value; }

    // Métodos de negocio
    public boolean checkStock() {
        // Si es DIGITAL, siempre hay stock (o lo manejamos diferente)
        if ("DIGITAL".equalsIgnoreCase(format)) return true;
        return availableCopies > 0;
    }
    
    public void decreaseStock() {
        if ("DIGITAL".equalsIgnoreCase(format)) return; // No resta stock si es digital
        
        if (checkStock()) {
            availableCopies--;
        } else {
            throw new IllegalStateException("Stock no disponible.");
        }
    }
    
    public void increaseStock() {
        if ("DIGITAL".equalsIgnoreCase(format)) return; // No aumenta stock si es digital
        
        if (availableCopies < totalCopies) {
            availableCopies++;
        }
    }
}