-- =====================================================================
-- ParkSmart - Smart Multi-Level Parking Management System
-- schema.sql : creates the `parksmart` database and all tables.
--
-- Run:  mysql -u root -p < database/schema.sql
--
-- WARNING: drops and recreates the database (all data is lost).
--
-- Design notes
--  * Enum-like columns are VARCHAR + CHECK; the allowed values are exactly
--    the Java enum constant names (VehicleType, SlotType, ...), so
--    Enum.valueOf() maps them 1:1.
--  * Money is DECIMAL (never FLOAT/DOUBLE) to avoid rounding errors.
--  * Times are DATETIME in IST (the JDBC URL sets serverTimezone=Asia/Kolkata).
--  * parking_slots.status is a deliberate denormalisation: "OCCUPIED" could
--    be derived from an ACTIVE ticket, but storing it lets us (a) mark slots
--    MAINTENANCE and (b) claim a slot atomically with a conditional UPDATE.
--    The application always changes it in the SAME transaction as the ticket.
--  * MySQL has no partial unique indexes, so "one ACTIVE ticket per vehicle"
--    and "one ACTIVE ticket per slot" are enforced with STORED generated
--    columns that are NULL for COMPLETED tickets (UNIQUE ignores NULLs).
-- =====================================================================

DROP DATABASE IF EXISTS parksmart;
CREATE DATABASE parksmart CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE parksmart;

-- ---------------------------------------------------------------------
-- Floors of the multi-level facility
-- ---------------------------------------------------------------------
CREATE TABLE parking_floors (
    floor_id      INT          NOT NULL AUTO_INCREMENT,
    floor_number  TINYINT      NOT NULL,
    floor_name    VARCHAR(50)  NOT NULL,
    PRIMARY KEY (floor_id),
    UNIQUE KEY uq_floor_number (floor_number)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Individual parking slots (each belongs to exactly one floor)
-- ---------------------------------------------------------------------
CREATE TABLE parking_slots (
    slot_id      INT          NOT NULL AUTO_INCREMENT,
    slot_code    VARCHAR(10)  NOT NULL,
    floor_id     INT          NOT NULL,
    slot_number  SMALLINT     NOT NULL,
    slot_type    VARCHAR(10)  NOT NULL,
    status       VARCHAR(12)  NOT NULL DEFAULT 'AVAILABLE',
    PRIMARY KEY (slot_id),
    UNIQUE KEY uq_slot_code (slot_code),
    UNIQUE KEY uq_floor_slot (floor_id, slot_number),
    KEY idx_slot_status_type (status, slot_type),
    CONSTRAINT fk_slot_floor FOREIGN KEY (floor_id) REFERENCES parking_floors (floor_id),
    CONSTRAINT chk_slot_type   CHECK (slot_type IN ('SMALL', 'MEDIUM', 'LARGE')),
    CONSTRAINT chk_slot_status CHECK (status IN ('AVAILABLE', 'OCCUPIED', 'MAINTENANCE'))
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Vehicles ever seen by the facility (registration number is the natural key)
-- ---------------------------------------------------------------------
CREATE TABLE vehicles (
    vehicle_id           BIGINT        NOT NULL AUTO_INCREMENT,
    registration_number  VARCHAR(15)   NOT NULL,
    vehicle_type         VARCHAR(10)   NOT NULL,
    customer_name        VARCHAR(100)  NULL,
    created_at           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (vehicle_id),
    UNIQUE KEY uq_vehicle_registration (registration_number),
    CONSTRAINT chk_vehicle_type CHECK (vehicle_type IN ('BIKE', 'CAR', 'TRUCK'))
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Hourly tariff per vehicle type (read at checkout, snapshotted on the ticket)
-- ---------------------------------------------------------------------
CREATE TABLE parking_rates (
    rate_id       INT           NOT NULL AUTO_INCREMENT,
    vehicle_type  VARCHAR(10)   NOT NULL,
    hourly_rate   DECIMAL(8,2)  NOT NULL,
    updated_at    DATETIME      NULL,
    PRIMARY KEY (rate_id),
    UNIQUE KEY uq_rate_vehicle_type (vehicle_type),
    CONSTRAINT chk_rate_vehicle_type CHECK (vehicle_type IN ('BIKE', 'CAR', 'TRUCK')),
    CONSTRAINT chk_rate_positive     CHECK (hourly_rate > 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Parking tickets: one row per visit (ACTIVE while parked, COMPLETED after exit)
-- ---------------------------------------------------------------------
CREATE TABLE parking_tickets (
    ticket_id      BIGINT         NOT NULL AUTO_INCREMENT,
    vehicle_id     BIGINT         NOT NULL,
    slot_id        INT            NOT NULL,
    entry_time     DATETIME       NOT NULL,
    exit_time      DATETIME       NULL,
    ticket_status  VARCHAR(10)    NOT NULL,
    billed_hours   INT            NULL,
    hourly_rate    DECIMAL(8,2)   NULL,      -- snapshot of the rate at checkout
    total_amount   DECIMAL(10,2)  NULL,

    -- Business-rule enforcement (MySQL has no partial unique index):
    -- these columns hold the id only while the ticket is ACTIVE, NULL otherwise.
    active_vehicle_key BIGINT AS (IF(ticket_status = 'ACTIVE', vehicle_id, NULL)) STORED,
    active_slot_key    INT    AS (IF(ticket_status = 'ACTIVE', slot_id,    NULL)) STORED,

    PRIMARY KEY (ticket_id),
    UNIQUE KEY uq_one_active_ticket_per_vehicle (active_vehicle_key),
    UNIQUE KEY uq_one_active_ticket_per_slot    (active_slot_key),
    KEY idx_ticket_entry_time (entry_time),
    KEY idx_ticket_status (ticket_status),
    CONSTRAINT fk_ticket_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (vehicle_id),
    CONSTRAINT fk_ticket_slot    FOREIGN KEY (slot_id)    REFERENCES parking_slots (slot_id),
    CONSTRAINT chk_ticket_status CHECK (ticket_status IN ('ACTIVE', 'COMPLETED')),
    CONSTRAINT chk_ticket_times  CHECK (exit_time IS NULL OR exit_time >= entry_time)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Payments: at most ONE per ticket (UNIQUE ticket_id => no double payment)
-- ---------------------------------------------------------------------
CREATE TABLE payments (
    payment_id         BIGINT         NOT NULL AUTO_INCREMENT,
    ticket_id          BIGINT         NOT NULL,
    amount             DECIMAL(10,2)  NOT NULL,
    payment_method     VARCHAR(10)    NOT NULL,
    payment_reference  VARCHAR(50)    NULL,   -- UPI ref / card last 4 / cash change note. NEVER a full card number.
    payment_time       DATETIME       NOT NULL,
    payment_status     VARCHAR(10)    NOT NULL DEFAULT 'SUCCESS',
    PRIMARY KEY (payment_id),
    UNIQUE KEY uq_payment_ticket (ticket_id),
    KEY idx_payment_time (payment_time),
    CONSTRAINT fk_payment_ticket FOREIGN KEY (ticket_id) REFERENCES parking_tickets (ticket_id),
    CONSTRAINT chk_payment_amount CHECK (amount >= 0),
    CONSTRAINT chk_payment_method CHECK (payment_method IN ('CASH', 'UPI', 'CARD')),
    CONSTRAINT chk_payment_status CHECK (payment_status IN ('SUCCESS'))
) ENGINE = InnoDB;
