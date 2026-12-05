-- ============================================================
-- Hotel Management System — Schéma de base de données
-- Base : hotel_management
-- ============================================================

CREATE DATABASE IF NOT EXISTS hotel_management
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE hotel_management;

-- ------------------------------------------------------------
-- Table : users (personnel de l'hôtel)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    full_name       VARCHAR(150)    NOT NULL,
    email           VARCHAR(255)    NOT NULL UNIQUE,
    password_hash   VARCHAR(255)    NOT NULL,
    role            ENUM('ADMIN', 'RECEPTIONIST') NOT NULL DEFAULT 'RECEPTIONIST',
    enabled         BOOLEAN         NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_users_email (email),
    INDEX idx_users_role (role)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Table : room_types (types de chambres)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS room_types (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100)    NOT NULL UNIQUE,
    description     TEXT,
    capacity        INT             NOT NULL CHECK (capacity > 0),
    base_price      DECIMAL(10,2)   NOT NULL CHECK (base_price >= 0),
    enabled         BOOLEAN         NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_room_types_name (name)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Table : rooms (chambres)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS rooms (
    id                   INT AUTO_INCREMENT PRIMARY KEY,
    number               VARCHAR(20)     NOT NULL UNIQUE,
    floor                INT             NOT NULL,
    room_type_id         INT             NOT NULL,
    housekeeping_status  ENUM('CLEAN', 'DIRTY', 'MAINTENANCE') NOT NULL DEFAULT 'CLEAN',
    enabled              BOOLEAN         NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_rooms_room_type FOREIGN KEY (room_type_id)
        REFERENCES room_types(id) ON UPDATE CASCADE,

    INDEX idx_rooms_number (number),
    INDEX idx_rooms_room_type_id (room_type_id),
    INDEX idx_rooms_housekeeping_status (housekeeping_status),
    INDEX idx_rooms_enabled (enabled)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Table : customers (clients)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS customers (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    first_name      VARCHAR(100)    NOT NULL,
    last_name       VARCHAR(100)    NOT NULL,
    email           VARCHAR(255)    UNIQUE,
    phone           VARCHAR(30),
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_customers_email (email),
    INDEX idx_customers_last_name (last_name),
    INDEX idx_customers_phone (phone)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Table : reservations
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS reservations (
    id                   INT AUTO_INCREMENT PRIMARY KEY,
    reference            VARCHAR(20)     NOT NULL UNIQUE,
    customer_id          INT             NOT NULL,
    created_by_user_id   INT,
    check_in_date        DATE            NOT NULL,
    check_out_date       DATE            NOT NULL,
    actual_check_in_at   TIMESTAMP       NULL DEFAULT NULL,
    actual_check_out_at  TIMESTAMP       NULL DEFAULT NULL,
    status               ENUM('PENDING', 'CONFIRMED', 'CHECKED_IN', 'CHECKED_OUT', 'CANCELLED')
                                         NOT NULL DEFAULT 'CONFIRMED',
    adults               INT             NOT NULL DEFAULT 1 CHECK (adults > 0),
    children             INT             NOT NULL DEFAULT 0 CHECK (children >= 0),
    total_amount         DECIMAL(10,2)   NOT NULL DEFAULT 0.00,
    notes                TEXT,
    created_at           TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_reservations_customer FOREIGN KEY (customer_id)
        REFERENCES customers(id) ON UPDATE CASCADE,
    CONSTRAINT fk_reservations_user FOREIGN KEY (created_by_user_id)
        REFERENCES users(id) ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT chk_dates CHECK (check_out_date > check_in_date),

    INDEX idx_reservations_reference (reference),
    INDEX idx_reservations_customer_id (customer_id),
    INDEX idx_reservations_status (status),
    INDEX idx_reservations_check_in_date (check_in_date),
    INDEX idx_reservations_check_out_date (check_out_date),
    INDEX idx_reservations_created_by (created_by_user_id)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Table : reservation_rooms (association réservation ↔ chambre)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS reservation_rooms (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    reservation_id   INT             NOT NULL,
    room_id          INT             NOT NULL,
    nightly_rate     DECIMAL(10,2)   NOT NULL CHECK (nightly_rate >= 0),
    created_at       TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_rr_reservation FOREIGN KEY (reservation_id)
        REFERENCES reservations(id) ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_rr_room FOREIGN KEY (room_id)
        REFERENCES rooms(id) ON UPDATE CASCADE,
    CONSTRAINT uq_reservation_room UNIQUE (reservation_id, room_id),

    INDEX idx_rr_reservation_id (reservation_id),
    INDEX idx_rr_room_id (room_id)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Données initiales : types de chambres par défaut
-- ------------------------------------------------------------
INSERT IGNORE INTO room_types (name, description, capacity, base_price) VALUES
    ('Standard',  'Chambre standard avec lit double',                    2, 100.00),
    ('Deluxe',    'Chambre deluxe avec vue et équipements supérieurs',   3, 180.00),
    ('Suite',     'Suite spacieuse avec salon séparé',                   4, 300.00);

-- ------------------------------------------------------------
-- Données initiales : compte administrateur par défaut
-- Mot de passe par défaut : Admin@123  (BCrypt hash)
-- À CHANGER en production
-- ------------------------------------------------------------
INSERT IGNORE INTO users (full_name, email, password_hash, role) VALUES
    ('Administrateur', 'admin@hotel.tn',
     '$2a$12$LJ3m4yst2yBJOixyPlBJCOQBIKn6ZN1BkPMqcEAl9iR9IQFhVH0Gu',
     'ADMIN');
