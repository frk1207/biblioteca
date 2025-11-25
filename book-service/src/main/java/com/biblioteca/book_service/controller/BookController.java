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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.book_service.dto.BookRequest;
import com.biblioteca.book_service.dto.BookResponse;
import com.biblioteca.book_service.service.BookService;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
@Validated
public class BookController {

    private final BookService bookService;

    // 📘 Obtener todos (Público para autenticados)
    @GetMapping
    @PreAuthorize("isAuthenticated()") 
    public Flux<BookResponse> getAllBooks() {
        return bookService.getAllBooks();
    }

    // 🔍 Buscar uno (Público para autenticados)
    @GetMapping("/{isbn}")
    @PreAuthorize("isAuthenticated()")
    public Mono<ResponseEntity<BookResponse>> getBookByIsbn(@PathVariable String isbn) {
        return bookService.findBookByIsbn(isbn)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    // 🆕 BÚSQUEDA AVANZADA (Autor, Categoría o Título)
    // Ejemplo: GET /api/books/search?authorId=1
    @GetMapping("/search")
    @PreAuthorize("isAuthenticated()")
    public Flux<BookResponse> searchBooks(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Long authorId) {
        
        // 1. Buscar por Autor
        if (authorId != null) {
            // Asegúrate de tener este método en tu BookService
            return bookService.getBooksByAuthorId(authorId); 
        }
        // 2. Buscar por Categoría
        if (category != null && !category.isBlank()) {
            return bookService.getBooksByCategory(category);
        }
        // 3. Buscar por Título
        if (query != null && !query.isBlank()) {
            return bookService.searchBooks(query);
        }
        // Si no hay filtros, devolvemos todo el catálogo
        return bookService.getAllBooks(); 
    }

    // 📗 Crear (Solo Staff)
    @PostMapping
    @PreAuthorize("hasRole('ROLE_ADMIN') or hasRole('ROLE_LIBRARIAN')")
    public Mono<ResponseEntity<BookResponse>> createBook(@RequestBody @Validated BookRequest request) {
        return bookService.createBook(request)
                .map(book -> ResponseEntity.status(HttpStatus.CREATED).body(book));
    }

    // 📙 Actualizar (Solo Staff)
    @PutMapping("/{isbn}")
    @PreAuthorize("hasRole('ROLE_ADMIN') or hasRole('ROLE_LIBRARIAN')")
    public Mono<ResponseEntity<BookResponse>> updateBook(@PathVariable String isbn, @RequestBody @Validated BookRequest request) {
        return bookService.updateBook(isbn, request)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    // 📕 Eliminar (Solo Admin)
    @DeleteMapping("/{isbn}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public Mono<ResponseEntity<Void>> deleteBook(@PathVariable String isbn) {
        return bookService.deleteBook(isbn)
                .then(Mono.just(ResponseEntity.noContent().build())); // Retorna 204 No Content
    }

    // 🔄 Actualizar stock (Sistema interno)
    // Permitimos 'isAuthenticated' para que el Loan-Service (que usa el token del usuario) pueda llamar aquí.
    @PutMapping("/{isbn}/stock")
    @PreAuthorize("isAuthenticated()") 
    public Mono<ResponseEntity<Void>> updateStock(@PathVariable String isbn, @RequestParam int change) {
        return bookService.updateStock(isbn, change)
                .then(Mono.just(ResponseEntity.ok().build()));
    }
}