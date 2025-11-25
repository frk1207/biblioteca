package com.biblioteca.book_service.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping; 
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping; 
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.book_service.dto.AuthorRequest;
import com.biblioteca.book_service.model.Author;
import com.biblioteca.book_service.service.AuthorService;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/authors")
@RequiredArgsConstructor
@Validated
public class AuthorController {

    private final AuthorService authorService;

    //  CREAR AUTOR  (POST) - ADMIN/LIBRARIAN
    @PostMapping
    @PreAuthorize("hasRole('ROLE_ADMIN') or hasRole('ROLE_LIBRARIAN')")
    public Mono<ResponseEntity<Author>> createAuthor(@RequestBody AuthorRequest request) {
        Author author = new Author();
        author.setFirstName(request.getFirstName());
        author.setLastName(request.getLastName());
        
        return authorService.createAuthor(author)
                .map(a -> ResponseEntity.status(HttpStatus.CREATED).body(a));
    }
    
    // VER TODOS (GET) - ADMIN/LIBRARIAN
    @GetMapping
    @PreAuthorize("hasRole('ROLE_ADMIN') or hasRole('ROLE_LIBRARIAN')")
    public Flux<Author> getAllAuthors() {
        return authorService.findAll();
    }

    // BUSCAR POR ID (GET) - ADMIN/LIBRARIAN
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN') or hasRole('ROLE_LIBRARIAN')")
    public Mono<ResponseEntity<Author>> getAuthorById(@PathVariable Long id) {
        return authorService.findById(id)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    // ACTUALIZAR AUTOR (PUT) - ADMIN
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public Mono<ResponseEntity<Author>> updateAuthor(@PathVariable Long id, @RequestBody AuthorRequest request) {
        return authorService.findById(id)
                .flatMap(author -> {
                    if (request.getFirstName() != null) author.setFirstName(request.getFirstName());
                    if (request.getLastName() != null) author.setLastName(request.getLastName());
                    return authorService.createAuthor(author);
                })
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }
    
    // ELIMINAR AUTOR (DELETE) - ADMIN
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public Mono<ResponseEntity<Void>> deleteAuthor(@PathVariable Long id) {
        return authorService.findById(id)
                .flatMap(author -> authorService.delete(author))
                .then(Mono.just(ResponseEntity.noContent().build()));
    }
}