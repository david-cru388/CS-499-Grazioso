/*
 * File:     RescueAnimal.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 * Date:     2026-11-12
 * Version:  1.0
 *
 * Purpose:
 *   Provides the shared base for every rescue animal, including fields and
 *   rules that dogs and monkeys have in common.
 *
 * Design notes:
 *   This abstract base allows only the real Dog and Monkey subtypes. Its
 *   constructor validates all shared fields so invalid animals cannot exist,
 *   even outside the menu (database, seed data, and tests). Shared fields
 *   are mostly immutable, while the repository assigns the ID rather than the user.
 */

package io.github.davidcru388.grazioso.model;

import java.time.LocalDate;

import io.github.davidcru388.grazioso.validation.InputValidator;
import io.github.davidcru388.grazioso.validation.ValidationException;

public abstract class RescueAnimal {
    // Public constants give the menu and constructors one source for the age limits.
    public static final int MIN_AGE = 0;
    public static final int MAX_AGE = 30;

    // Zero means "not saved yet"; assignId is the only setter and rejects reassignment.
    private long id;
    // All animal data is fixed at intake except training status, reservation,
    // and in-service country, since these change over the animal's life.
    private final AnimalType type;
    private final String name;
    private final Gender gender;
    private final int ageYears;
    private final double weightLb;
    private final LocalDate acquisitionDate;
    private final String acquisitionCountry;
    private TrainingStatus trainingStatus;
    private boolean reserved;
    private String inServiceCountry;

    protected RescueAnimal(
            AnimalType type,
            String name,
            Gender gender,
            int ageYears,
            double weightLb,
            // Each subclass supplies realistic limits for its species, allowing
            // the base class to validate weight once for every rescue animal.
            double minWeightLb,
            double maxWeightLb,
            LocalDate acquisitionDate,
            String acquisitionCountry,
            TrainingStatus trainingStatus,
            boolean reserved,
            String inServiceCountry) {
        // Animals are created from the menu, database, seed data, and tests,
        // so the constructor validates choices that callers outside the menu may bypass.
        if (type == null) {
            throw new ValidationException("Animal type is required.");
        }
        if (gender == null) {
            throw new ValidationException("Gender is required.");
        }
        if (trainingStatus == null) {
            throw new ValidationException("Training status is required.");
        }
        if (acquisitionDate == null) {
            throw new ValidationException("Acquisition date is required.");
        }
        // The same reason as the constructor's other checks: menu prompts are not
        // the only path, so future-date validation cannot live only in the UI.
        if (acquisitionDate.isAfter(LocalDate.now())) {
            throw new ValidationException("Acquisition date cannot be in the future.");
        }

        this.type = type;
        this.name = InputValidator.validateName(name);
        this.gender = gender;
        this.ageYears = InputValidator.requireInRange(ageYears, "Age", MIN_AGE, MAX_AGE);
        this.weightLb = InputValidator.requireInRange(
                weightLb, "Weight", minWeightLb, maxWeightLb);
        this.acquisitionDate = acquisitionDate;
        this.acquisitionCountry = InputValidator.validateText(acquisitionCountry, "Acquisition country");
        this.trainingStatus = trainingStatus;
        this.reserved = reserved;
        this.inServiceCountry = InputValidator.validateText(inServiceCountry, "In-service country");
    }

    public long getId() {
        return id;
    }

    // Invalid or reassigned IDs are treated as programming errors,
    // not user-input validation errors.
    public void assignId(long id) {
        if (this.id != 0) {
            throw new IllegalStateException("Animal ID has already been assigned.");
        }
        if (id <= 0) {
            throw new IllegalArgumentException("Animal ID must be greater than zero.");
        }
        this.id = id;
    }

    public AnimalType getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public Gender getGender() {
        return gender;
    }

    public int getAgeYears() {
        return ageYears;
    }

    public double getWeightLb() {
        return weightLb;
    }

    public LocalDate getAcquisitionDate() {
        return acquisitionDate;
    }

    public String getAcquisitionCountry() {
        return acquisitionCountry;
    }

    public TrainingStatus getTrainingStatus() {
        return trainingStatus;
    }

    public void setTrainingStatus(TrainingStatus trainingStatus) {
        if (trainingStatus == null) {
            throw new ValidationException("Training status is required.");
        }
        this.trainingStatus = trainingStatus;
    }

    public boolean isReserved() {
        return reserved;
    }

    // Reservation eligibility belongs to the service layer, so this accepts either
    // value.
    public void setReserved(boolean reserved) {
        this.reserved = reserved;
    }

    public String getInServiceCountry() {
        return inServiceCountry;
    }

    public void setInServiceCountry(String inServiceCountry) {
        // A setter must validate too, or an animal could become invalid after creation.
        this.inServiceCountry = InputValidator.validateText(inServiceCountry, "In-service country");
    }
}