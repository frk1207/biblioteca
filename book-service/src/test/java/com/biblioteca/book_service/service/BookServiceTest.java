package com.biblioteca.book_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.biblioteca.book_service.model.Book;
import com.biblioteca.book_service.repository.AuthorRepository;
import com.biblioteca.book_service.repository.BookRepository;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;
    
    @Mock
    private AuthorRepository authorRepository;

    @InjectMocks
    private BookService bookService;
    
    private Book sampleBook;
    private final String ISBN = "1234567890";

    @BeforeEach
    void setUp() {
        sampleBook = new Book();
        sampleBook.setIsbn(ISBN);
        sampleBook.setTotalCopies(10);
        sampleBook.setAvailableCopies(5);
        sampleBook.setAuthorId(1L); // Importante para R2DBC
    }

    // ----------------------------------------------------
    // Prueba 1: Disminución de Stock (Préstamo)
    // ----------------------------------------------------
    @Test
    void testDecreaseStockSuccess() {
        // 1. Mockear comportamiento: Devuelve un Mono con el libro
        when(bookRepository.findById(ISBN)).thenReturn(Mono.just(sampleBook));
        // Como el servicio llama a save(), también debemos mockearlo
        when(bookRepository.save(any(Book.class))).thenReturn(Mono.just(sampleBook));
        
        // 2. Ejecución y Verificación con StepVerifier
        // StepVerifier se suscribe al Mono<Void> y espera que termine sin errores (verifyComplete)
        StepVerifier.create(bookService.updateStock(ISBN, -2))
            .verifyComplete();

        // 3. Aserciones clásicas: Verificamos que el objeto en memoria cambió
        assertEquals(3, sampleBook.getAvailableCopies(), "El stock disponible debe ser 3 después del préstamo.");
        
        verify(bookRepository, times(1)).findById(ISBN);
        verify(bookRepository, times(1)).save(sampleBook);
    }
    
    // ----------------------------------------------------
    // Prueba 2: Fallo por Stock Insuficiente
    // ----------------------------------------------------
    @Test
    void testDecreaseStockFailureWhenZero() {
        sampleBook.setAvailableCopies(0);
        
        when(bookRepository.findById(ISBN)).thenReturn(Mono.just(sampleBook));
        // No mockeamos save() porque esperamos que falle antes de llegar ahí
        
        // Verificamos que el flujo lance un error (expectError)
        StepVerifier.create(bookService.updateStock(ISBN, -1))
            .expectError(IllegalStateException.class) // Esperamos esta excepción
            .verify();
        
        assertEquals(0, sampleBook.getAvailableCopies());
    }
    
    // ----------------------------------------------------
    // Prueba 3: Aumento de Stock (Devolución)
    // ----------------------------------------------------
    @Test
    void testIncreaseStockSuccess() {
        when(bookRepository.findById(ISBN)).thenReturn(Mono.just(sampleBook));
        when(bookRepository.save(any(Book.class))).thenReturn(Mono.just(sampleBook));
        
        StepVerifier.create(bookService.updateStock(ISBN, 3)) // Devolución de 3 copias
            .verifyComplete();

        assertEquals(8, sampleBook.getAvailableCopies(), "El stock debe aumentar a 8 después de la devolución.");
    }
    
    // ----------------------------------------------------
    // Prueba 4: Fallo si el Libro No Existe
    // ----------------------------------------------------
    @Test
    void testUpdateStockThrowsExceptionIfBookNotFound() {
        // Simulamos que la BD devuelve vacío (Mono.empty)
        when(bookRepository.findById("UNKNOWN")).thenReturn(Mono.empty());
        
        StepVerifier.create(bookService.updateStock("UNKNOWN", -1))
            .expectError(RuntimeException.class) // Esperamos error "Libro no encontrado"
            .verify();
    }
}