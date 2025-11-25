package com.biblioteca.user_service.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import com.biblioteca.user_service.model.User;

import reactor.core.publisher.Mono;

public interface UserRepository extends ReactiveMongoRepository<User, String> {

    Mono<User> findByUsername(String username);
}