/*
 * File:     AnimalRepository.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 * Date:     2026-11-12
 * Version:  1.0
 *
 * Purpose:
 *   Defines the storage operations used by the rescue animal service.
 *
 * Design notes:
 *   The service depends on this interface rather than a specific storage
 *   implementation, allowing the planned HashMap and SQLite repositories to
 *   replace the current implementation without changing service code.
 * 
 */

package io.github.davidcru388.grazioso.repository;

import java.util.List;
import java.util.Optional;

import io.github.davidcru388.grazioso.model.RescueAnimal;

public interface AnimalRepository {
    RescueAnimal save(RescueAnimal animal);

    // This method belongs on the interface because persistent repositories must
    // save the reservation change, while in-memory repositories update their state.
    // updating only a temporary copy in memory would not change the saved record.
    boolean markReserved(long id);

    Optional<RescueAnimal> findById(long id);

    List<RescueAnimal> findByName(String name);

    List<RescueAnimal> findAll();
}
