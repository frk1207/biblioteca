package com.biblioteca.user_service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

// 1. Configuramos el entorno web en un puerto aleatorio para no chocar con el 8081 real
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient // 2. Habilita el cliente reactivo
class UserServiceApplicationTests {

    @Autowired
    private WebTestClient webTestClient; // Nuestro "Postman" automático

    @Test
    void contextLoads() {
        // Esta prueba pasa si la aplicación logra iniciar correctamente.
    }

    @Test
    void validateSecurityIsActive() {
        // Intentamos entrar a una ruta protegida SIN token.
        // Debería rechazarnos con 401 Unauthorized.
        // Si esto pasa, significa que WebFlux y Security están trabajando juntos.
        
        webTestClient.get().uri("/api/users")
            .exchange() // Ejecuta la petición
            .expectStatus().isUnauthorized(); // Esperamos un 401
    }
}