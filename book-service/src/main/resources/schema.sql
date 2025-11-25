CREATE TABLE IF NOT EXISTS authors (
    id SERIAL PRIMARY KEY,
    first_name VARCHAR(255),
    last_name VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS books (
    isbn VARCHAR(255) PRIMARY KEY,
    title VARCHAR(255),
    publication_year INTEGER,
    total_copies INTEGER,
    available_copies INTEGER,
    author_id INTEGER,
    CONSTRAINT fk_author FOREIGN KEY (author_id) REFERENCES authors(id)
);