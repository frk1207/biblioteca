package com.biblioteca.book_service.repository;

import org.springframework.data.r2dbc.repository.R2dbcRepository;

import com.biblioteca.book_service.model.Book;

import reactor.core.publisher.Flux;

public interface BookRepository extends R2dbcRepository<Book, String> {
    
    // 🔍 Búsqueda por Título (Ignorando mayúsculas/minúsculas)
    Flux<Book> findByTitleContainingIgnoreCase(String title);

    // 🔍 Búsqueda por Categoría
    Flux<Book> findByCategoryContainingIgnoreCase(String category);
    
    // 🔍 Búsqueda por Autor (ID)
    Flux<Book> findByAuthorId(Long authorId);
}