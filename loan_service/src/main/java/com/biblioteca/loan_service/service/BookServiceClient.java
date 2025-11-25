package com.biblioteca.loan_service.service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;

@Component
public class BookServiceClient {

    private final WebClient webClient;
    private final ReactiveCircuitBreaker circuitBreaker;

    public BookServiceClient(WebClient.Builder webClientBuilder,               /////////////////////////////////
                             @Value("${book.service.url}") String bookServiceUrl,
                             ReactiveCircuitBreakerFactory cbFactory) {
        this.webClient = webClientBuilder.baseUrl(bookServiceUrl).build();
        // Creamos una instancia del Circuit Breaker llamada "books"
        this.circuitBreaker = cbFactory.create("books");
    }

    // MÉTODO PROTEGIDO: Check Available
    public Mono<Boolean> checkAvailable(String token, String isbn) {
        Mono<Boolean> remoteCall = webClient.get()
            .uri("/api/books/{isbn}", isbn)
            .header("Authorization", token.startsWith("Bearer ") ? token : "Bearer " + token)
            .retrieve()
            .bodyToMono(Map.class)
            .map(map -> {
                Object avail = map.get("availableCopies");
                if (avail instanceof Number) {
                    return ((Number) avail).intValue() > 0;
                }
                return false;
            });

        // CIRCUIT BREAKER             ////////////////////////////////
        return circuitBreaker.run(remoteCall, throwable -> fallbackCheckAvailable(isbn, throwable));
    }

    // MÉTODO PROTEGIDO: Change Stock
    public Mono<Void> changeStock(String token, String isbn, int change) {
        Mono<Void> remoteCall = webClient.put()
            .uri(uriBuilder -> uriBuilder.path("/api/books/{isbn}/stock")
                                         .queryParam("change", change)
                                         .build(isbn))
            .header("Authorization", token.startsWith("Bearer ") ? token : "Bearer " + token)
            .retrieve()
            .onStatus(status -> status.isError(), response -> 
                Mono.error(new RuntimeException("Error Book-Service: " + response.statusCode())))
            .bodyToMono(Void.class);

        // CIRCUIT BREAKER
        return circuitBreaker.run(remoteCall, throwable -> fallbackChangeStock(isbn, throwable));
    }

    // MÉTODOS FALLBACK (Plan B cuando falla el servicio)

    private Mono<Boolean> fallbackCheckAvailable(String isbn, Throwable t) {
        System.out.println("⚠️ Circuit Breaker activado para checkAvailable: " + t.getMessage());
        // Si el servicio de libros está caído, asumimos que NO hay stock para no arriesgarnos
        return Mono.just(false);
    }

    private Mono<Void> fallbackChangeStock(String isbn, Throwable t) {
        System.out.println("⚠️ Circuit Breaker activado para changeStock: " + t.getMessage());
        // Si no podemos cambiar el stock, lanzamos error para cancelar el préstamo
        return Mono.error(new RuntimeException("El sistema de libros no está disponible temporalmente."));
    }
}