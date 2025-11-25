package com.biblioteca.user_service.service;

import java.util.Collections;
import java.util.Set;

import org.springframework.security.core.userdetails.ReactiveUserDetailsService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.biblioteca.user_service.dto.RegisterRequest;
import com.biblioteca.user_service.dto.UserUpdateRequest;
import com.biblioteca.user_service.model.Role;
import com.biblioteca.user_service.model.User;
import com.biblioteca.user_service.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class UserService implements ReactiveUserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // --- Lógica de Spring Security ---
    @Override
    public Mono<UserDetails> findByUsername(String username) {
        return userRepository.findByUsername(username)
                .cast(UserDetails.class)
                .switchIfEmpty(Mono.error(new UsernameNotFoundException("Usuario no encontrado: " + username)));
    }

    // Listar todos (GET /api/users)
    public Flux<User> findAll() {
        return userRepository.findAll();
    }

    // Buscar uno por username
    public Mono<User> findUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }
    
    // ELIMINACIÓN DE USUARIO (DELETE)
    public Mono<Void> deleteUser(String userId) {
        return userRepository.findById(userId)
                .switchIfEmpty(Mono.error(new RuntimeException("Usuario no encontrado para eliminación.")))
                .flatMap(userRepository::delete)
                .then(); 
    }

    // NUEVO: ACTUALIZAR USUARIO (PUT)
    public Mono<User> updateUser(String userId, UserUpdateRequest request) {
        return userRepository.findById(userId)
                .switchIfEmpty(Mono.error(new RuntimeException("Usuario no encontrado.")))
                .flatMap(user -> {
                    boolean changed = false;

                    // Actualizar Email
                    if (request.getEmail() != null && !request.getEmail().isBlank()) {
                        user.setEmail(request.getEmail());
                        changed = true;
                    }
                    
                    //  Actualizar Password 
                    if (request.getPassword() != null && !request.getPassword().isBlank()) {
                        user.setPassword(passwordEncoder.encode(request.getPassword()));
                        changed = true;
                    }

                    // Actualizar Rol 
                    if (request.getRole() != null && !request.getRole().isBlank()) {
                        try {
                            Role roleEnum = Role.valueOf(request.getRole().toUpperCase());
                            user.setRoles(Collections.singleton(roleEnum));
                            changed = true;
                        } catch (IllegalArgumentException e) {
                            return Mono.error(new IllegalArgumentException("Rol inválido: " + request.getRole()));
                        }
                    }

                    // si nada cambió, retornamos el usuario tal cual para ahorrar una escritura en BD
                    if (!changed) {
                        return Mono.just(user);
                    }

                    return userRepository.save(user);
                });
    }

    // CREACIÓN DE USUARIOS (POST)
    
    public Mono<User> registerNewUser(RegisterRequest request) {
        String assignedRole = request.getRole() != null ? request.getRole() : Role.USER.name();
        return createUserWithRole(request, assignedRole);
    }

    public Mono<User> createUserWithRole(RegisterRequest request, String roleString) {
        return userRepository.findByUsername(request.getUsername())
                .flatMap(existingUser -> Mono.<User>error(new RuntimeException("El nombre de usuario ya existe.")))
                .switchIfEmpty(Mono.defer(() -> {
                    Role roleEnum = Role.valueOf(roleString);
                    Set<Role> roles = Collections.singleton(roleEnum);

                    User user = new User();
                    user.setUsername(request.getUsername());
                    user.setEmail(request.getEmail());
                    user.setRoles(roles);
                    user.setPassword(passwordEncoder.encode(request.getPassword()));
                    
                    return userRepository.save(user);
                }));
    }
}