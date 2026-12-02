/*
 * File:     ConsoleMenu.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 * Date:     2026-11-14
 * Version:  1.0
 *
 * Purpose:
 *   Provides the console interface for managing rescue animals.
 *
 * Design notes:
 *   Receives input and output streams through its constructor so it can be
 *   tested without depending on System.in and System.out. Each action catches
 *   its own errors, so one failed operation does not end the program.
 */

package io.github.davidcru388.grazioso.ui;

import java.io.PrintStream;
import java.util.Scanner;
import java.util.function.Function;

import io.github.davidcru388.grazioso.model.Dog;
import io.github.davidcru388.grazioso.model.Gender;
import io.github.davidcru388.grazioso.model.RescueAnimal;
import io.github.davidcru388.grazioso.model.TrainingStatus;
import io.github.davidcru388.grazioso.repository.RepositoryException;
import io.github.davidcru388.grazioso.service.RescueAnimalService;
import io.github.davidcru388.grazioso.validation.InputValidator;
import io.github.davidcru388.grazioso.validation.ValidationException;

public class ConsoleMenu {
    private final RescueAnimalService service;
    private final Scanner in;
    private final PrintStream out;

    public ConsoleMenu(RescueAnimalService service, Scanner in, PrintStream out) {
        this.service = service;
        this.in = in;
        this.out = out;
    }

    public void run() {
        while (true) {
            out.println();
            out.println("Rescue Animal System");
            out.println("1. Add a dog");
            out.println("2. List all animals");
            out.println("3. List available animals");
            out.println("4. Reserve an animal");
            out.println("5. Quit");

            int choice = prompt("Choice", s -> InputValidator.parseMenuChoice(s, 5));
            switch (choice) {
                case 1 -> addDog();
                case 2 -> listAllAnimals();
                case 3 -> listAvailableAnimals();
                case 4 -> reserveAnimal();
                case 5 -> {
                    // Returning exits the loop instead of terminating the JVM, which
                    // preserves testability and leaves normal application cleanup intact.
                    return;
                }
                // This is impossible for validated choices, but a later menu item
                // needs an explicit case and should fail immediately if it is missed.
                default -> throw new IllegalStateException("Unexpected menu choice: " + choice);
            }
        }
    }

    private void addDog() {
        String name = prompt("Name", InputValidator::validateName);
        String breed = prompt("Breed", s -> InputValidator.validateText(s, "Breed"));
        Gender gender = promptGender();
        int ageYears = prompt("Age", InputValidator::parseAge);
        double weightLb = prompt(
                "Weight (lb)",
                s -> InputValidator.parseMeasurement(
                        s, "Weight", Dog.MIN_WEIGHT_LB, Dog.MAX_WEIGHT_LB));
        var acquisitionDate = prompt("Acquisition date (yyyy-MM-dd)", InputValidator::parseDate);
        String acquisitionCountry = prompt("Acquisition country",
                s -> InputValidator.validateText(s, "Acquisition country"));
        TrainingStatus trainingStatus = promptTrainingStatus();
        String inServiceCountry = prompt("In-service country",
                s -> InputValidator.validateText(s, "In-service country"));

        try {
            // Newly entered animals are not reserved.
            Dog dog = new Dog(
                    name,
                    gender,
                    ageYears,
                    weightLb,
                    acquisitionDate,
                    acquisitionCountry,
                    trainingStatus,
                    false,
                    inServiceCountry,
                    breed);
            service.intake(dog);
            out.println("Dog added with ID " + dog.getId() + ".");
        } catch (ValidationException e) {
            // Prompted fields were checked individually, but the constructor also
            // validates cross-field and shared model rules.
            out.println(e.getMessage());
        } catch (RepositoryException e) {
            // Show a plain storage message while keeping SQL details in the exception.
            out.println(e.getMessage());
        }
    }

    private Gender promptGender() {
        // Numbered choices turn typo-prone free-text answers into enum selections.
        Gender[] values = Gender.values();
        out.println("Gender:");
        for (int i = 0; i < values.length; i++) {
            out.println((i + 1) + ". " + values[i].getDisplayName());
        }
        int choice = prompt("Gender choice", s -> InputValidator.parseMenuChoice(s, values.length));
        // The menu presents 1-based choices while Java arrays use zero-based indexes.
        return values[choice - 1];
    }

    private TrainingStatus promptTrainingStatus() {
        // Numbered choices prevent invalid spellings such as "in-service".
        TrainingStatus[] values = TrainingStatus.values();
        out.println("Training status:");
        for (int i = 0; i < values.length; i++) {
            out.println((i + 1) + ". " + values[i].getDisplayName());
        }
        int choice = prompt(
                "Training status choice",
                s -> InputValidator.parseMenuChoice(s, values.length));
        // The menu presents 1-based choices while Java arrays use zero-based indexes.
        return values[choice - 1];
    }

    private void listAnimals(Iterable<RescueAnimal> animals) {
        // Both animal lists use this printer, replacing the original copy-pasted
        // dog and monkey loops with one common display format.
        for (RescueAnimal animal : animals) {
            out.println(
                    "ID: " + animal.getId()
                            + ", Type: " + animal.getType().getDisplayName()
                            + ", Name: " + animal.getName()
                            + ", Training status: " + animal.getTrainingStatus().getDisplayName()
                            + ", Reserved: " + (animal.isReserved() ? "yes" : "no"));
        }
    }

    private void listAllAnimals() {
        try {
            listAnimals(service.findAll());
        } catch (RepositoryException e) {
            // Show a plain storage message while keeping SQL details in the exception.
            out.println(e.getMessage());
        }
    }

    private void listAvailableAnimals() {
        try {
            listAnimals(service.availableAnimals());
        } catch (RepositoryException e) {
            // Show a plain storage message while keeping SQL details in the exception.
            out.println(e.getMessage());
        }
    }

    private void reserveAnimal() {
        int id = prompt("Animal ID", InputValidator::parseId);
        try {
            // The menu only identifies the animal; the service owns reservation
            // rules so status and reservation checks remain in one place.
            service.reserve(id);
            out.println("Animal " + id + " reserved.");
        } catch (ValidationException e) {
            out.println(e.getMessage());
        } catch (RepositoryException e) {
            // Show a plain storage message while keeping SQL details in the exception.
            out.println(e.getMessage());
        }
    }

    private <T> T prompt(String label, Function<String, T> parser) {
        // One generic re-prompt loop serves every field. The parser both converts
        // the text and rejects invalid values, with validation errors shown here.
        while (true) {
            out.print(label + ": ");
            if (!in.hasNextLine()) {
                throw new IllegalStateException("Input ended.");
            }
            try {
                return parser.apply(in.nextLine());
            } catch (ValidationException e) {
                out.println(e.getMessage());
            }
        }
    }
}
