package com.biblioteca.book_service.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.book_service.model.Author;
import com.biblioteca.book_service.repository.AuthorRepository;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class AuthorService {

    private final AuthorRepository authorRepository;

    // Crear o Actualizar
    @Transactional
    public Mono<Author> createAuthor(Author author) {
        return authorRepository.save(author);
    }

    // Buscar Todos
    @Transactional(readOnly = true)
    public Flux<Author> findAll() {
        return authorRepository.findAll();
    }

    // Buscar por ID
    @Transactional(readOnly = true)
    public Mono<Author> findById(Long id) {
        return authorRepository.findById(id);
    }

    // Borrar Autor
    @Transactional
    public Mono<Void> delete(Author author) {
        return authorRepository.delete(author);
    }
    
    // Sobrecarga para borrar por ID si fuera necesario
    @Transactional
    public Mono<Void> deleteById(Long id) {
        return authorRepository.deleteById(id);
    }
}