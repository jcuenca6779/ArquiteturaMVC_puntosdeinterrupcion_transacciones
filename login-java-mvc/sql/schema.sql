-- Script de creación de base de datos y tablas para el login MVC.
-- Ejecutar una sola vez desde la consola de MySQL o desde MySQL Workbench:
--     mysql -u root -p < schema.sql

CREATE DATABASE IF NOT EXISTS practicas_naranjo
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE practicas_naranjo;

CREATE TABLE IF NOT EXISTS users (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(50)  NOT NULL UNIQUE,
    email           VARCHAR(120) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS event_log (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_type  VARCHAR(20)  NOT NULL,
    username    VARCHAR(50)  NOT NULL,
    result      VARCHAR(255) NOT NULL,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================
-- Laboratorio B: Transferencia de fondos entre cuentas
-- (basado en el documento, escenario de atomicidad)
-- ============================================================

CREATE TABLE IF NOT EXISTS cuentas (
    cuenta_id  INT PRIMARY KEY,
    titular    VARCHAR(50) NOT NULL,
    saldo      DECIMAL(10,2) NOT NULL CHECK (saldo >= 0)
);

-- Datos iniciales (idempotente: si ya existen, no los toca)
INSERT IGNORE INTO cuentas (cuenta_id, titular, saldo) VALUES
    (1, 'Juan Perez',  1000.00),
    (2, 'Maria Lopez',  200.00);

-- Para resetear los saldos durante las demos:
--   UPDATE cuentas SET saldo = 1000.00 WHERE cuenta_id = 1;
--   UPDATE cuentas SET saldo =  200.00 WHERE cuenta_id = 2;
