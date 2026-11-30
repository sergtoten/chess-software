-- Se ejecuta una sola vez, cuando el volumen de MySQL está vacío (docker compose down -v para repetirlo).
-- MySQL lo ejecuta como root sobre la base MYSQL_DATABASE.

CREATE TABLE users (
    id         CHAR(36)    PRIMARY KEY,
    username   VARCHAR(30) NOT NULL UNIQUE,
    created_at TIMESTAMP   NOT NULL
);

CREATE TABLE credentials (
    user_id       CHAR(36)     PRIMARY KEY,
    password_hash VARCHAR(255) NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
