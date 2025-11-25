package com.biblioteca.user_service.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.biblioteca.user_service.dto.RegisterRequest;
import com.biblioteca.user_service.dto.UserUpdateRequest;
import com.biblioteca.user_service.model.Role;
import com.biblioteca.user_service.model.User;
import com.biblioteca.user_service.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // CREAR PERSONAL (POST) - ADMIN/LIBRARIAN
    @PostMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_LIBRARIAN')")
    public Mono<ResponseEntity<User>> createUserByStaff(
        @Valid @RequestBody RegisterRequest request, 
        Authentication authentication) {

        boolean isAdmin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_ADMIN"));
        
        String targetRoleString = request.getRole() != null ? request.getRole().toUpperCase() : Role.USER.name();

        if (targetRoleString.equals(Role.ADMIN.name()) || targetRoleString.equals(Role.LIBRARIAN.name())) {
            if (!isAdmin) {
                return Mono.error(new RuntimeException("⛔ Solo un ADMINISTRADOR puede crear bibliotecarios o administradores."));
            }
        }
        
        try {
            Role.valueOf(targetRoleString);
        } catch (IllegalArgumentException e) {
            return Mono.error(new IllegalArgumentException("El rol especificado no existe."));
        }

        return userService.createUserWithRole(request, targetRoleString)
            .map(user -> ResponseEntity.status(HttpStatus.CREATED).body(user));
    }

    // EDITAR USUARIO (PUT) - SOLO ADMIN
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public Mono<ResponseEntity<User>> updateUser(
            @PathVariable String id, 
            @RequestBody UserUpdateRequest request) {
        
        return userService.updateUser(id, request)
                .map(ResponseEntity::ok);
    }

    // VER UN USUARIO POR ID (GET) - ADMIN/LIBRARIAN
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN') or hasRole('ROLE_LIBRARIAN')")
    public Mono<ResponseEntity<User>> getUserById(@PathVariable String id) {
        return userService.findUserByUsername(id)
                .flatMap(u->Mono.just(u))
                .then(userService.findUserByUsername(id))
                .map(ResponseEntity::ok);

    }

    // VER TODOS (GET) - ADMIN/LIBRARIAN
    @GetMapping
    @PreAuthorize("hasRole('ROLE_ADMIN') or hasRole('ROLE_LIBRARIAN')")
    public Flux<User> getAllUsers() {
        return userService.findAll();
    }
    
    // ELIMINAR (DELETE) - SOLO ADMIN
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public Mono<ResponseEntity<Void>> deleteUser(@PathVariable String id, Authentication authentication) {
        // Prevenir que un usuario se elimine a sí mismo
        if (authentication.getName().equals(id)) { 
        }

        return userService.deleteUser(id)
                .thenReturn(ResponseEntity.noContent().build()); 
    }
}