-- =============================================================================
-- Script de Base de Datos MySQL — Security Muni (Municipalidad de San Joaquín)
-- Compatible con MySQL 8.x (Docker, XAMPP, Laragon, MySQL Workbench)
-- =============================================================================

CREATE DATABASE IF NOT EXISTS security_muni_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE security_muni_db;

CREATE TABLE IF NOT EXISTS usuarios (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    apellido VARCHAR(120) NOT NULL DEFAULT '',
    nacionalidad VARCHAR(80) NOT NULL DEFAULT 'Chilena',
    telefono VARCHAR(40) NOT NULL DEFAULT '',
    correo VARCHAR(160) NOT NULL UNIQUE,
    edad INT NULL,
    password VARCHAR(255) NOT NULL,
    acepta_terminos TINYINT(1) NOT NULL DEFAULT 1,
    quiere_notificaciones TINYINT(1) NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS casos_seguridad (
    id VARCHAR(64) PRIMARY KEY,
    titulo VARCHAR(200) NOT NULL,
    descripcion VARCHAR(1000) NOT NULL,
    categoria VARCHAR(50) NOT NULL,
    latitud DOUBLE NULL,
    longitud DOUBLE NULL,
    foto_uri VARCHAR(1024) NULL,
    estado VARCHAR(50) NOT NULL DEFAULT 'Pendiente'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Nota: Al iniciar el microservicio Spring Boot, DataInitializer inserta
-- automáticamente el usuario demo `admin` (clave `123` con hash BCrypt) y los
-- 3 reportes comunales iniciales si las tablas están vacías.
