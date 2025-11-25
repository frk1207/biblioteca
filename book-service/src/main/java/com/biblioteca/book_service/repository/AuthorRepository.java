package com.biblioteca.book_service.repository;

import org.springframework.data.r2dbc.repository.R2dbcRepository;

import com.biblioteca.book_service.model.Author;

public interface AuthorRepository extends R2dbcRepository<Author, Long> {
}