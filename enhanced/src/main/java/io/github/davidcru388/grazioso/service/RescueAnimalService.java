/*
 * File:     RescueAnimalService.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 * Date:     2026-11-13
 * Version:  1.0
 *
 * Purpose:
 *   Provides rescue animal operations and enforces reservation rules.
 *
 * Design notes:
 *   Receives its repository as a constructor dependency so storage
 *   implementations can be replaced without changing service behavior.
 *   availableAnimals() filters in O(n) and sorts the k available animals in
 *   O(k log k).
 * 
 */

package io.github.davidcru388.grazioso.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import io.github.davidcru388.grazioso.model.RescueAnimal;
import io.github.davidcru388.grazioso.model.TrainingStatus;
import io.github.davidcru388.grazioso.repository.AnimalRepository;
import io.github.davidcru388.grazioso.validation.ValidationException;

public class RescueAnimalService {
    private final AnimalRepository repository;

    // Dependency injection lets the same rules run with list, HashMap, or SQLite
    // storage; replacing the repository does not require changing this service.
    public RescueAnimalService(AnimalRepository repository) {
        this.repository = repository;
    }

    // These pass-through methods keep menu code out of storage details; business
    // rules can be added here later without changing the UI.
    public RescueAnimal intake(RescueAnimal animal) {
        return repository.save(animal);
    }

    public List<RescueAnimal> findByName(String name) {
        return repository.findByName(name);
    }

    public List<RescueAnimal> findAll() {
        return repository.findAll();
    }

    public RescueAnimal reserve(long id) {
        RescueAnimal animal = repository.findById(id)
                .orElseThrow(() -> new ValidationException("No animal found with ID " + id + "."));

        // Reservation rules belong in the service, so every caller gets the same
        // result regardless of whether it comes from a menu or another client.
        if (animal.getTrainingStatus() != TrainingStatus.IN_SERVICE) {
            throw new ValidationException("Only in-service animals can be reserved.");
        }
        if (animal.isReserved()) {
            throw new ValidationException("This animal is already reserved.");
        }

        // The check is not an atomic storage guarantee: SQLite can change between
        // the read and update, so markReserved's UPDATE is the real final guard.
        if (!repository.markReserved(id)) {
            throw new ValidationException("Animal with ID " + id + " could not be reserved.");
        }
        // Return the repository's saved state, not the object loaded before the update.
        return repository.findById(id)
                .orElseThrow(() -> new ValidationException("No animal found with ID " + id + "."));
    }

    public List<RescueAnimal> availableAnimals() {
        List<RescueAnimal> available = new ArrayList<>();
        // Filtering scans every animal in O(n) and works for all repository
        // implementations, keeping storage-specific reporting out of this method.
        for (RescueAnimal animal : repository.findAll()) {
            if (animal.getTrainingStatus() == TrainingStatus.IN_SERVICE && !animal.isReserved()) {
                available.add(animal);
            }
        }

        // Sorting only k available animals costs O(k log k); the ID tie-breaker
        // makes same-name results deterministic instead of dependent on intake order.
        available.sort(Comparator
                .comparing(RescueAnimal::getName, String.CASE_INSENSITIVE_ORDER)
                .thenComparingLong(RescueAnimal::getId));
        return available;
    }
}
