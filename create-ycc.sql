-- Cria as tabelas para um esquema de desenvolvimento vazio.
CREATE SCHEMA IF NOT EXISTS nail_api;
USE nail_api;

-- Contas e contatos exclusivos, inclusive após desativação.
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(20),
    account_role VARCHAR(16) NOT NULL DEFAULT 'CLIENT',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT uq_users_phone UNIQUE (phone),
    CONSTRAINT chk_users_name CHECK (CHAR_LENGTH(TRIM(account_name)) > 0),
    CONSTRAINT chk_users_role CHECK (account_role IN ('ADMIN', 'CLIENT'))
);

-- Catálogo, modalidades ordenadas e imagem opcional armazenada separadamente.
CREATE TABLE IF NOT EXISTS nail_services (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    service_name VARCHAR(100) NOT NULL,
    service_description VARCHAR(500) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    has_photo BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_services_name CHECK (CHAR_LENGTH(TRIM(service_name)) > 0)
);

CREATE TABLE IF NOT EXISTS service_options (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    service_id BIGINT NOT NULL,
    display_order INT NOT NULL,
    option_kind VARCHAR(20) NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    duration_minutes INT NOT NULL,
    CONSTRAINT fk_options_service FOREIGN KEY (service_id) REFERENCES nail_services (id),
    CONSTRAINT chk_options_type CHECK (option_kind IN ('APLICACAO', 'MANUTENCAO')),
    CONSTRAINT chk_options_price CHECK (price >= 0),
    CONSTRAINT chk_options_duration CHECK (duration_minutes BETWEEN 1 AND 1440)
);

CREATE TABLE IF NOT EXISTS service_photos (
    service_id BIGINT PRIMARY KEY,
    content_type VARCHAR(32) NOT NULL,
    image_data MEDIUMBLOB NOT NULL,
    CONSTRAINT fk_photos_service FOREIGN KEY (service_id) REFERENCES nail_services (id)
);

-- Linha fixa usada para serializar alterações da agenda e evitar reservas sobrepostas.
CREATE TABLE IF NOT EXISTS schedule_lock (
    id INT PRIMARY KEY,
    CONSTRAINT chk_schedule_lock CHECK (id = 1)
);
INSERT IGNORE INTO schedule_lock (id) VALUES (1);

-- Reservas com nome e preço fixados no momento da contratação.
CREATE TABLE IF NOT EXISTS appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    service_id BIGINT NOT NULL,
    start_at DATETIME(6) NOT NULL,
    end_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    cancelled_at DATETIME(6),
    service_name VARCHAR(100) NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    appointment_state VARCHAR(16) NOT NULL DEFAULT 'SCHEDULED',
    CONSTRAINT fk_appointments_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_appointments_service FOREIGN KEY (service_id) REFERENCES nail_services (id),
    CONSTRAINT chk_appointment_interval CHECK (end_at > start_at),
    CONSTRAINT chk_appointment_price CHECK (price >= 0),
    CONSTRAINT chk_appointment_status CHECK (appointment_state IN ('SCHEDULED', 'CONFIRMED', 'COMPLETED', 'CANCELLED', 'NO_SHOW')),
    INDEX idx_appointments_client_start (user_id, start_at),
    INDEX idx_appointments_status_start (appointment_state, start_at),
    INDEX idx_appointments_created (created_at),
    INDEX idx_appointments_cancelled (cancelled_at)
);

-- Uma receita por reserva concluída. O filtro financeiro usa a data de conclusão.
CREATE TABLE IF NOT EXISTS revenues (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    appointment_id BIGINT NOT NULL,
    service_name VARCHAR(100) NOT NULL,
    completed_at DATETIME(6) NOT NULL,
    final_value DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_revenues_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id),
    CONSTRAINT uq_revenues_appointment UNIQUE (appointment_id),
    CONSTRAINT chk_revenues_value CHECK (final_value >= 0),
    INDEX idx_revenues_completed (completed_at)
);
