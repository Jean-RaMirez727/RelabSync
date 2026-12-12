-- V3__usuarios.sql
CREATE TABLE usuario (
    username  VARCHAR(60)  PRIMARY KEY,
    password  VARCHAR(100) NOT NULL,
    rol       VARCHAR(20)  NOT NULL CHECK (rol IN ('SOLICITANTE', 'LABORATORISTA')),
    enabled   BOOLEAN      NOT NULL DEFAULT TRUE
);

-- Contraseña de todos: "password"
INSERT INTO usuario (username, password, rol) VALUES
    ('solicitante1',   '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'SOLICITANTE'),
    ('solicitante2',   '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'SOLICITANTE'),
    ('laboratorista1', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'LABORATORISTA');