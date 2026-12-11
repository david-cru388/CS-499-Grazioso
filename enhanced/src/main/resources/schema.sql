-- Author: David Cruz
-- Date: 2026-11-23
-- Version: 1
-- Purpose: Defines the SQLite schema for rescue animals and enum lookups.
-- Design notes: Separate dog and monkey tables store animal-specific fields.
-- CHECK constraints repeat Java validation so every future data path is protected.

-- Lookup tables keep the allowed values in one place and let SQLite reject
-- unknown statuses or species written by any future client or tool.
CREATE TABLE IF NOT EXISTS training_status (
    id          INTEGER PRIMARY KEY,
    status_name TEXT NOT NULL UNIQUE
);

-- These statements run at every startup, so IF NOT EXISTS and OR IGNORE must
-- make them safe to repeat without duplicate lookup rows or startup failures.
INSERT OR IGNORE INTO training_status (id, status_name) VALUES
    (1, 'INTAKE'),
    (2, 'PHASE_I'),
    (3, 'PHASE_II'),
    (4, 'PHASE_III'),
    (5, 'PHASE_IV'),
    (6, 'PHASE_V'),
    (7, 'IN_SERVICE');

-- This lookup is also used by every startup; IF NOT EXISTS and OR IGNORE keep
-- the allowed monkey species stable and prevent duplicate lookup rows.
CREATE TABLE IF NOT EXISTS monkey_species (
    id          INTEGER PRIMARY KEY,
    species_name TEXT NOT NULL UNIQUE
);

INSERT OR IGNORE INTO monkey_species (id, species_name) VALUES
    (1, 'MARMOSET'),
    (2, 'GUENON'),
    (3, 'SQUIRREL_MONKEY'),
    (4, 'CAPUCHIN'),
    (5, 'MACAQUE'),
    (6, 'TAMARIN');

-- Extra database protection (defense in depth): these constraints keep bad rows out even if a hand
-- edit, another tool, or a future code path skips the Java validation.
CREATE TABLE IF NOT EXISTS animal (
    id                 INTEGER PRIMARY KEY,
    animal_type        TEXT NOT NULL CHECK (animal_type IN ('DOG', 'MONKEY')),
    name               TEXT NOT NULL CHECK (length(name) BETWEEN 1 AND 40),
    gender             TEXT NOT NULL CHECK (gender IN ('MALE', 'FEMALE')),
    age_years          INTEGER NOT NULL CHECK (age_years BETWEEN 0 AND 30),
    -- Dogs and monkeys have different realistic weight ranges, matching the
    -- Dog and Monkey constants used by the Java constructors. The _lb unit
    -- makes the stored measurement explicit and prevents unit ambiguity.
    weight_lb          REAL NOT NULL CHECK (
                           (animal_type = 'DOG' AND weight_lb BETWEEN 1 AND 250)
                           OR
                           (animal_type = 'MONKEY' AND weight_lb BETWEEN 0.1 AND 60)
                       ),
    -- SQLite has no native DATE type, so ISO text keeps the data sortable.
    -- date(x) = x rejects impossible calendar dates such as 2024-02-30.
    acquisition_date   TEXT NOT NULL CHECK (
                           length(acquisition_date) = 10
                           AND date(acquisition_date) = acquisition_date
                       ),
    acquisition_country TEXT NOT NULL,
    training_status_id INTEGER NOT NULL REFERENCES training_status(id),
    -- SQLite has no boolean type, so reservation state is represented as 0/1.
    reserved           INTEGER NOT NULL CHECK (reserved IN (0, 1)),
    in_service_country TEXT NOT NULL
);

-- Separate dog and monkey tables avoid storing unrelated fields in the animal table.
-- ON DELETE CASCADE prevents orphaned dog or monkey rows after an animal deletion.
CREATE TABLE IF NOT EXISTS dog (
    animal_id INTEGER PRIMARY KEY REFERENCES animal(id) ON DELETE CASCADE,
    breed     TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS monkey (
    animal_id       INTEGER PRIMARY KEY REFERENCES animal(id) ON DELETE CASCADE,
    species_id      INTEGER NOT NULL REFERENCES monkey_species(id),
    -- _in names keep every monkey measurement unit explicit (E1 decision).
    tail_length_in  REAL NOT NULL CHECK (tail_length_in BETWEEN 1 AND 40),
    height_in       REAL NOT NULL CHECK (height_in BETWEEN 1 AND 48),
    body_length_in  REAL NOT NULL CHECK (body_length_in BETWEEN 1 AND 40)
);

-- lower(name) matches findByName's lower(a.name) = ? query, allowing the
-- lookup to use the index instead of scanning every animal row.
CREATE INDEX IF NOT EXISTS idx_animal_name ON animal (lower(name));
-- This index has no current SQL-side consumer: availableAnimals() currently
-- loads all rows with findAll() and filters in Java. It is reserved for a
-- future query that can filter on training status and reservation state.
CREATE INDEX IF NOT EXISTS idx_animal_available
    ON animal (training_status_id, reserved);

-- This marker identifies the schema version for a future migration runner.
-- No migration runner is included in this version of the application.
PRAGMA user_version = 1;