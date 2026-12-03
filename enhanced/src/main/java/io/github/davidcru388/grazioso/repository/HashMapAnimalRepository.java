/*
 * File:     HashMapAnimalRepository.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 * Date:     2026-11-18
 * Version:  1.0
 *
 * Purpose:
 *   Stores rescue animals using maps indexed by ID and name.
 *
 * Design notes:
 *   Replaces linear scans with hash indexes behind the same repository
 *   interface, so the service and menu do not change. 
 */

package io.github.davidcru388.grazioso.repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import io.github.davidcru388.grazioso.model.RescueAnimal;

public class HashMapAnimalRepository implements AnimalRepository {
    // LinkedHashMap preserves intake order while retaining O(1) average lookups.
    private final Map<Long, RescueAnimal> byId = new LinkedHashMap<>();
    // Each name can match multiple animals, so each normalized key owns a list.
    private final Map<String, List<RescueAnimal>> byName = new HashMap<>();
    // The repository assigns IDs because callers do not choose them; incrementing
    // the counter gives every saved animal a unique ID with no collisions.
    private long nextId = 1;

    private static String nameKey(String name) {
        // Locale.ROOT keeps lowercasing consistent on every machine. Names are
        // ASCII-only, so Unicode normalization is unnecessary.
        return name.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public RescueAnimal save(RescueAnimal animal) {
        // Keep both indexes in sync.
        animal.assignId(nextId++);
        byId.put(animal.getId(), animal);
        byName.computeIfAbsent(nameKey(animal.getName()), k -> new ArrayList<>()).add(animal);
        return animal;
    }

    @Override
    public boolean markReserved(long id) {
        // The service enforces status and reservation rules; this repository
        // only records the requested change for the matching saved animal.
        RescueAnimal animal = byId.get(id);
        if (animal == null) {
            return false;
        }
        animal.setReserved(true);
        return true;
    }

    @Override
    public Optional<RescueAnimal> findById(long id) {
        // O(1) average lookup, compared with the O(n) scan in InMemoryAnimalRepository.
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public List<RescueAnimal> findByName(String name) {
        if (name == null) {
            return List.of();
        }
        // O(1) average lookup plus k matches.
        return List.copyOf(byName.getOrDefault(nameKey(name), List.of()));
    }

    @Override
    public List<RescueAnimal> findAll() {
        // O(n) is necessary because this method returns every animal.
        return List.copyOf(byId.values());
    }
}
