/*
 * File:     SqliteAnimalRepository.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 * Date:     2026-11-24
 * Version:  1.0
 *
 * Purpose:
 *   Persists and retrieves rescue animals using SQLite.
 *
 * Design notes:
 *   Implements AnimalRepository so the service can use SQLite without
 *   depending on JDBC or changing its behavior.
 *   Each operation opens a separate connection, avoiding shared connection
 *   state at the cost of a little overhead per call. The schema is created
 *   on startup so a brand-new database needs no setup step.
 */

package io.github.davidcru388.grazioso.repository;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

import io.github.davidcru388.grazioso.model.AnimalType;
import io.github.davidcru388.grazioso.model.Dog;
import io.github.davidcru388.grazioso.model.Gender;
import io.github.davidcru388.grazioso.model.Monkey;
import io.github.davidcru388.grazioso.model.MonkeySpecies;
import io.github.davidcru388.grazioso.model.RescueAnimal;
import io.github.davidcru388.grazioso.model.TrainingStatus;

public class SqliteAnimalRepository implements AnimalRepository {
    // LEFT JOINs load one animal and its optional subtype in a single query:
    // a dog has no monkey row and vice versa, but the animal row must remain.
    private static final String BASE_SELECT = """
            SELECT a.id, a.animal_type, a.name, a.gender, a.age_years, a.weight_lb,
                   a.acquisition_date, a.acquisition_country, ts.status_name,
                   a.reserved, a.in_service_country, d.breed, ms.species_name,
                   m.tail_length_in, m.height_in, m.body_length_in
            FROM animal a
            JOIN training_status ts ON ts.id = a.training_status_id
            LEFT JOIN dog d ON d.animal_id = a.id
            LEFT JOIN monkey m ON m.animal_id = a.id
            LEFT JOIN monkey_species ms ON ms.id = m.species_id
            """;

    private final String jdbcUrl;

    public SqliteAnimalRepository(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
        // Initializing before the app starts means the database is ready for use,
        // and a broken database fails where App can show a plain startup message.
        initializeSchema();
    }

    private Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(jdbcUrl);
        try (Statement statement = connection.createStatement()) {
            // SQLite disables foreign-key enforcement by default, and this setting
            // applies per connection, so enable it every time a connection is opened.
            statement.execute("PRAGMA foreign_keys = ON");
            return connection;
        } catch (SQLException e) {
            // Close the connection before rethrowing so failed setup does not leave it open.
            connection.close();
            throw e;
        }
    }

    private void initializeSchema() {
        String schema;
        try (InputStream stream = getClass().getResourceAsStream("/schema.sql")) {
            if (stream == null) {
                throw new RepositoryException(
                        "Could not load the database schema.",
                        new IOException("Classpath resource /schema.sql was not found."));
            }
            try (BufferedReader reader =
                    new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                schema = reader.lines()
                        // The split on ";" would break if a semicolon appeared inside
                        // a comment, so comments must be removed before splitting.
                        .filter(line -> !line.stripLeading().startsWith("--"))
                        .collect(Collectors.joining("\n"));
            }
        } catch (IOException e) {
            throw new RepositoryException("Could not read the database schema.", e);
        }

        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            for (String sql : schema.split(";")) {
                if (!sql.isBlank()) {
                    statement.execute(sql);
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException("Could not initialize the database schema.", e);
        }
    }

    @Override
    public RescueAnimal save(RescueAnimal animal) {
        // Check before writing because a committed row cannot be undone by ID assignment.
        if (animal.getId() != 0) {
            throw new IllegalStateException("Animal has already been saved.");
        }

        // A missing enum lookup yields NULL and the NOT NULL constraint rejects the insert.
        String insertAnimal = """
                INSERT INTO animal (
                    animal_type, name, gender, age_years, weight_lb, acquisition_date,
                    acquisition_country, training_status_id, reserved, in_service_country
                ) VALUES (?, ?, ?, ?, ?, ?, ?, (SELECT id FROM training_status WHERE status_name = ?), ?, ?)
                """;

        try (Connection connection = connect()) {
            try {
                // The animal and its subtype must succeed or fail together; otherwise
                // a crash could leave an animal without its Dog or Monkey row.
                connection.setAutoCommit(false);
                long newId;
                // The database owns ID assignment so IDs remain unique across
                // restarts, and the generated key links the subtype row to the animal.
                try (PreparedStatement statement = connection.prepareStatement(
                        insertAnimal, Statement.RETURN_GENERATED_KEYS)) {
                    // Parameters are bound with ? rather than concatenated into SQL,
                    // preventing SQL injection and keeping user text out of the query.
                    statement.setString(1, animal.getType().name());
                    statement.setString(2, animal.getName());
                    statement.setString(3, animal.getGender().name());
                    statement.setInt(4, animal.getAgeYears());
                    statement.setDouble(5, animal.getWeightLb());
                    statement.setString(6, animal.getAcquisitionDate().toString());
                    statement.setString(7, animal.getAcquisitionCountry());
                    // Look up the status by name, not enum ordinal, so reordering the
                    // enum later cannot silently change the meaning of saved data.
                    statement.setString(8, animal.getTrainingStatus().name());
                    statement.setInt(9, animal.isReserved() ? 1 : 0);
                    statement.setString(10, animal.getInServiceCountry());
                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("The insert did not return a generated ID.");
                        }
                        newId = keys.getLong(1);
                    }
                }

                if (animal instanceof Dog dog) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO dog (animal_id, breed) VALUES (?, ?)")) {
                        statement.setLong(1, newId);
                        statement.setString(2, dog.getBreed());
                        statement.executeUpdate();
                    }
                } else if (animal instanceof Monkey monkey) {
                    try (PreparedStatement statement = connection.prepareStatement("""
                            INSERT INTO monkey (
                                animal_id, species_id, tail_length_in, height_in, body_length_in
                            ) VALUES (?, (SELECT id FROM monkey_species WHERE species_name = ?), ?, ?, ?)
                            """)) {
                        statement.setLong(1, newId);
                        statement.setString(2, monkey.getSpecies().name());
                        statement.setDouble(3, monkey.getTailLengthIn());
                        statement.setDouble(4, monkey.getHeightIn());
                        statement.setDouble(5, monkey.getBodyLengthIn());
                        statement.executeUpdate();
                    }
                } else {
                    // A newly supported subtype must be added deliberately to persistence;
                    // failing loudly prevents a future subtype from saving half a record.
                    throw new SQLException("Unsupported rescue animal subtype.");
                }

                connection.commit();
                // Assign only after both rows are safely committed.
                animal.assignId(newId);
                return animal;
            } catch (SQLException e) {
                // Roll back so a failed subtype insert cannot leave an animal row alone.
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Could not save the animal.", e);
        }
    }

    @Override
    public boolean markReserved(long id) {
        // Check and update in one statement so status cannot change between them.
        String sql = """
                UPDATE animal
                SET reserved = 1
                WHERE id = ?
                  AND reserved = 0
                  AND training_status_id = (
                      SELECT id FROM training_status WHERE status_name = 'IN_SERVICE'
                  )
                """;
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RepositoryException("Could not reserve the animal.", e);
        }
    }

    @Override
    public Optional<RescueAnimal> findById(long id) {
        String sql = BASE_SELECT + " WHERE a.id = ?";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet results = statement.executeQuery()) {
                return results.next() ? Optional.of(mapRow(results)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Could not find the animal.", e);
        }
    }

    @Override
    public List<RescueAnimal> findByName(String name) {
        if (name == null) {
            // Match the HashMap repository's contract for a missing name.
            return List.of();
        }

        String sql = BASE_SELECT + " WHERE lower(a.name) = ?";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            // Locale.ROOT makes casing consistent across machines and matches the
            // lower(name) index used by the database query.
            statement.setString(1, name.strip().toLowerCase(Locale.ROOT));
            try (ResultSet results = statement.executeQuery()) {
                List<RescueAnimal> animals = new ArrayList<>();
                while (results.next()) {
                    animals.add(mapRow(results));
                }
                // Read-only results prevent callers from mutating the repository through
                // the list, consistent with the other repository implementations.
                return List.copyOf(animals);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Could not find animals by name.", e);
        }
    }

    @Override
    public List<RescueAnimal> findAll() {
        // ID order is predictable and matches the in-memory repositories; shared
        // tests and caller-facing behavior therefore do not depend on row ordering.
        String sql = BASE_SELECT + " ORDER BY a.id";
        try (Connection connection = connect();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet results = statement.executeQuery()) {
            List<RescueAnimal> animals = new ArrayList<>();
            while (results.next()) {
                animals.add(mapRow(results));
            }
            // A read-only list prevents callers from changing the repository's result state.
            return List.copyOf(animals);
        } catch (SQLException e) {
            throw new RepositoryException("Could not load animals.", e);
        }
    }

    private RescueAnimal mapRow(ResultSet results) throws SQLException {
        AnimalType type = AnimalType.valueOf(results.getString("animal_type"));
        Gender gender = Gender.valueOf(results.getString("gender"));
        TrainingStatus status = TrainingStatus.valueOf(results.getString("status_name"));
        LocalDate acquisitionDate = LocalDate.parse(results.getString("acquisition_date"));
        boolean reserved = results.getInt("reserved") == 1;

        // Reuse validating constructors so invalid hand-edited rows are rejected on load.
        RescueAnimal animal;
        if (type == AnimalType.DOG) {
            animal = new Dog(
                    results.getString("name"),
                    gender,
                    results.getInt("age_years"),
                    results.getDouble("weight_lb"),
                    acquisitionDate,
                    results.getString("acquisition_country"),
                    status,
                    reserved,
                    results.getString("in_service_country"),
                    results.getString("breed"));
        } else {
            animal = new Monkey(
                    results.getString("name"),
                    gender,
                    results.getInt("age_years"),
                    results.getDouble("weight_lb"),
                    acquisitionDate,
                    results.getString("acquisition_country"),
                    status,
                    reserved,
                    results.getString("in_service_country"),
                    MonkeySpecies.valueOf(results.getString("species_name")),
                    results.getDouble("tail_length_in"),
                    results.getDouble("height_in"),
                    results.getDouble("body_length_in"));
        }
        animal.assignId(results.getLong("id"));
        return animal;
    }
}