package com.biblioteca.book_service.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.biblioteca.book_service.dto.BookRequest;
import com.biblioteca.book_service.dto.BookResponse;
import com.biblioteca.book_service.model.Book;
import com.biblioteca.book_service.repository.AuthorRepository;
import com.biblioteca.book_service.repository.BookRepository;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;

    // ----------------------------------------------------
    // 1. Mapeo Asíncrono (Manual Join)
    // ----------------------------------------------------
    private Mono<BookResponse> mapToResponse(Book book) {
        BookResponse response = new BookResponse();
        response.setIsbn(book.getIsbn());
        response.setTitle(book.getTitle());
        response.setPublicationYear(book.getPublicationYear());
        response.setAvailableCopies(book.getAvailableCopies());
        // Mapear también los nuevos campos en la respuesta si el DTO lo soporta (opcional por ahora)
        // response.setCategory(book.getCategory()); 

        if (book.getAuthorId() == null) {
            return Mono.just(response);
        }

        return authorRepository.findById(book.getAuthorId())
                .map(author -> {
                    response.setAuthorFullName(author.getFirstName() + " " + author.getLastName());
                    return response;
                })
                .defaultIfEmpty(response); 
    }

    // ----------------------------------------------------
    // 2. CRUD Reactivo
    // ----------------------------------------------------

    @Transactional                                                       
    public Mono<BookResponse> createBook(BookRequest request) {
        return bookRepository.existsById(request.getIsbn())
            .flatMap(exists -> {
                if (exists) {
                    return Mono.error(new RuntimeException("El ISBN ya está registrado."));
                }
                return authorRepository.findById(request.getAuthorId())
                    .switchIfEmpty(Mono.error(new RuntimeException("Autor no encontrado.")))
                    .flatMap(author -> {
                        Book book = new Book();
                        book.setIsbn(request.getIsbn());
                        book.setTitle(request.getTitle());
                        book.setPublicationYear(request.getPublicationYear());
                        book.setTotalCopies(request.getTotalCopies());
                        book.setAvailableCopies(request.getTotalCopies());
                        book.setAuthorId(author.getId()); 

                        // 🆕 MAPEO DE NUEVOS CAMPOS (Categoría y Formato)
                        // Si no vienen en el request, ponemos valores por defecto
                        book.setCategory(request.getCategory() != null ? request.getCategory() : "General");
                        book.setFormat(request.getFormat() != null ? request.getFormat() : "PHYSICAL");

                        // Corrección para R2DBC (Persistable)
                        book.setIsNew(true); 

                        return bookRepository.save(book);
                    });
            })
            .flatMap(this::mapToResponse);
    }

    @Transactional
    public Mono<BookResponse> updateBook(String isbn, BookRequest request) {
        return bookRepository.findById(isbn)
                .switchIfEmpty(Mono.error(new RuntimeException("Libro no encontrado para actualización.")))
                .flatMap(book -> {
                    book.setTitle(request.getTitle());
                    book.setPublicationYear(request.getPublicationYear());
                    
                    // 🆕 ACTUALIZACIÓN DE NUEVOS CAMPOS
                    if (request.getCategory() != null) book.setCategory(request.getCategory());
                    if (request.getFormat() != null) book.setFormat(request.getFormat());
                    
                    return bookRepository.save(book);
                })
                .flatMap(this::mapToResponse);
    }

    @Transactional
    public Mono<Void> deleteBook(String isbn) {
        return bookRepository.existsById(isbn)
                .flatMap(exists -> {
                    if (!exists) {
                        return Mono.error(new RuntimeException("Libro no encontrado para eliminación."));
                    }
                    return bookRepository.deleteById(isbn);
                });
    }
    
    @Transactional(readOnly = true)
    public Flux<BookResponse> getAllBooks() {
        return bookRepository.findAll()
                .flatMap(this::mapToResponse);
    }

    // ----------------------------------------------------
    // 🔍 NUEVOS MÉTODOS DE BÚSQUEDA AVANZADA
    // ----------------------------------------------------
    
    @Transactional(readOnly = true)
    public Mono<BookResponse> findBookByIsbn(String isbn) {
        return bookRepository.findById(isbn)
                .switchIfEmpty(Mono.error(new RuntimeException("Libro no encontrado")))
                .flatMap(this::mapToResponse);
    }

    // Búsqueda por texto en el título
    @Transactional(readOnly = true)
    public Flux<BookResponse> searchBooks(String query) {
        return bookRepository.findByTitleContainingIgnoreCase(query)
                .flatMap(this::mapToResponse);
    }
    
    // Búsqueda por categoría exacta
    @Transactional(readOnly = true)
    public Flux<BookResponse> getBooksByCategory(String category) {
        return bookRepository.findByCategoryContainingIgnoreCase(category)
                .flatMap(this::mapToResponse);
    }

    // 🆕 Búsqueda por ID de Autor (El método que faltaba)
    @Transactional(readOnly = true)
    public Flux<BookResponse> getBooksByAuthorId(Long authorId) {
        return bookRepository.findByAuthorId(authorId)
                .flatMap(this::mapToResponse);
    }

    // ----------------------------------------------------
    // 3. Lógica de Stock
    // ----------------------------------------------------

    @Transactional
    public Mono<Void> updateStock(String isbn, int change) {
        return bookRepository.findById(isbn)
                .switchIfEmpty(Mono.error(new RuntimeException("Libro no encontrado con ISBN: " + isbn)))
                .flatMap(book -> {
                    try {
                        if (change > 0) {
                            for (int i = 0; i < change; i++) book.increaseStock();
                        } else if (change < 0) {
                            for (int i = 0; i < Math.abs(change); i++) book.decreaseStock();
                        }
                        return bookRepository.save(book);
                    } catch (IllegalStateException e) {
                        return Mono.error(e);
                    }
                })
                .then();
    }
}