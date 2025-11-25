package com.biblioteca.user_service.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.user_service.dto.JwtAuthResponse;
import com.biblioteca.user_service.dto.LoginRequest;
import com.biblioteca.user_service.dto.RegisterRequest;
import com.biblioteca.user_service.model.User;
import com.biblioteca.user_service.security.JwtTokenProvider;
import com.biblioteca.user_service.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final ReactiveAuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final UserService userService;

    @PostMapping("/register")
    public Mono<ResponseEntity<String>> registerUser(@Valid @RequestBody RegisterRequest request) {
        return userService.registerNewUser(request)
            .map(newUser -> new ResponseEntity<>(
                "Usuario registrado exitosamente con ID: " + newUser.getId(), 
                HttpStatus.CREATED
            ))
            // Si ocurre una excepción ej usuario duplicado
            .onErrorResume(e -> Mono.just(
                new ResponseEntity<>(e.getMessage(), HttpStatus.BAD_REQUEST)
            ));
    }

    @PostMapping("/login")
    public Mono<ResponseEntity<JwtAuthResponse>> authenticateUser(@Valid @RequestBody LoginRequest request) {
        return authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            )
            // Si la autenticación es exitosa, obtenemos el principal
            .map(auth -> (User) auth.getPrincipal()) 
            // Generamos el token usando el método sobrecargado que creamos
            .map(user -> {
                String jwt = tokenProvider.generateToken(user);
                return ResponseEntity.ok(new JwtAuthResponse(jwt, "Bearer", user.getUsername()));
            })
            // Si falla la autenticación contraseña incorrecta, etc.
            .onErrorResume(BadCredentialsException.class, e -> 
                Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build())
            )
            // Otros errores
            .onErrorResume(e -> 
                Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build())
            );
    }

    @GetMapping("/test/secured")
    public Mono<ResponseEntity<String>> testSecuredEndpoint() {
        return Mono.just(ResponseEntity.ok("Acceso Exitoso: Este es un recurso protegido por JWT (Versión Reactiva)."));
    }
}