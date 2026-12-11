/*
 * File:     ConsoleMenu.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 *   Date:     2026-12-11
 *   Version:  1.1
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
import java.time.LocalDate;
import java.util.Scanner;
import java.util.function.Function;

import io.github.davidcru388.grazioso.model.Dog;
import io.github.davidcru388.grazioso.model.Gender;
import io.github.davidcru388.grazioso.model.Monkey;
import io.github.davidcru388.grazioso.model.MonkeySpecies;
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

    // Shared answers are collected once for both dog and monkey intake.
    private record AnimalBasics(
            String name,
            Gender gender,
            int ageYears,
            LocalDate acquisitionDate,
            String acquisitionCountry,
            TrainingStatus trainingStatus,
            String inServiceCountry) {
    }

    public ConsoleMenu(RescueAnimalService service, Scanner in, PrintStream out) {
        this.service = service;
        this.in = in;
        this.out = out;
    }

    public void run() {
        try {
            while (true) {
                out.println();
                out.println("Rescue Animal System");
                out.println("1. Add a dog");
                out.println("2. Add a monkey");
                out.println("3. List all animals");
                out.println("4. List available animals");
                out.println("5. Reserve an animal");
                out.println("6. Quit");

                int choice = prompt("Choice", s -> InputValidator.parseMenuChoice(s, 6));
                switch (choice) {
                    case 1 -> addDog();
                    case 2 -> addMonkey();
                    case 3 -> listAllAnimals();
                    case 4 -> listAvailableAnimals();
                    case 5 -> reserveAnimal();
                    case 6 -> {
                        // Returning exits the loop instead of terminating the JVM,
                        // preserving testability and normal application cleanup.
                        return;
                    }
                    // Validated input makes this unreachable, but a missed menu
                    // case should fail immediately rather than silently do nothing.
                    default -> throw new IllegalStateException(
                            "Unexpected menu choice: " + choice);
                }
            }
        } catch (InputEndedException e) {
            // Closing input is a normal way to leave, so exit quietly.
            out.println();
            out.println("Input ended. Exiting.");
        }
    }

    private void addDog() {
        AnimalBasics basics = promptBasics();
        String breed = prompt("Breed", s -> InputValidator.validateText(s, "Breed"));
        double weightLb = prompt(
                "Weight (lb)",
                s -> InputValidator.parseMeasurement(
                        s, "Weight", Dog.MIN_WEIGHT_LB, Dog.MAX_WEIGHT_LB));

        try {
            // Newly entered animals are not reserved.
            Dog dog = new Dog(
                    basics.name(),
                    basics.gender(),
                    basics.ageYears(),
                    weightLb,
                    basics.acquisitionDate(),
                    basics.acquisitionCountry(),
                    basics.trainingStatus(),
                    false,
                    basics.inServiceCountry(),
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

    private void addMonkey() {
        AnimalBasics basics = promptBasics();
        double weightLb = prompt(
                "Weight (lb)",
                s -> InputValidator.parseMeasurement(
                        s, "Weight", Monkey.MIN_WEIGHT_LB, Monkey.MAX_WEIGHT_LB));
        MonkeySpecies species = promptChoice(
                "Species", MonkeySpecies.values(), MonkeySpecies::getDisplayName);
        double tailLengthIn = prompt(
                "Tail length (in)",
                s -> InputValidator.parseMeasurement(
                        s, "Tail length",
                        Monkey.MIN_TAIL_LENGTH_IN, Monkey.MAX_TAIL_LENGTH_IN));
        double heightIn = prompt(
                "Height (in)",
                s -> InputValidator.parseMeasurement(
                        s, "Height", Monkey.MIN_HEIGHT_IN, Monkey.MAX_HEIGHT_IN));
        double bodyLengthIn = prompt(
                "Body length (in)",
                s -> InputValidator.parseMeasurement(
                        s, "Body length",
                        Monkey.MIN_BODY_LENGTH_IN, Monkey.MAX_BODY_LENGTH_IN));

        try {
            // Newly entered animals are not reserved.
            Monkey monkey = new Monkey(
                    basics.name(),
                    basics.gender(),
                    basics.ageYears(),
                    weightLb,
                    basics.acquisitionDate(),
                    basics.acquisitionCountry(),
                    basics.trainingStatus(),
                    false,
                    basics.inServiceCountry(),
                    species,
                    tailLengthIn,
                    heightIn,
                    bodyLengthIn);
            service.intake(monkey);
            out.println("Monkey added with ID " + monkey.getId() + ".");
        } catch (ValidationException e) {
            // Prompted fields were checked individually, but the constructor
            // provides the shared model validation and species rules.
            out.println(e.getMessage());
        } catch (RepositoryException e) {
            out.println(e.getMessage());
        }
    }

    private AnimalBasics promptBasics() {
        // Common questions are asked once for both animal types, avoiding duplicated
        // intake prompts while species-specific fields stay separate.
        String name = prompt("Name", InputValidator::validateName);
        Gender gender = promptChoice(
                "Gender", Gender.values(), Gender::getDisplayName);
        int ageYears = prompt("Age", InputValidator::parseAge);
        LocalDate acquisitionDate = prompt(
                "Acquisition date (yyyy-MM-dd)", InputValidator::parseDate);
        String acquisitionCountry = prompt(
                "Acquisition country",
                s -> InputValidator.validateText(s, "Acquisition country"));
        TrainingStatus trainingStatus = promptChoice(
                "Training status",
                TrainingStatus.values(),
                TrainingStatus::getDisplayName);
        String inServiceCountry = prompt(
                "In-service country",
                s -> InputValidator.validateText(s, "In-service country"));
        return new AnimalBasics(
                name,
                gender,
                ageYears,
                acquisitionDate,
                acquisitionCountry,
                trainingStatus,
                inServiceCountry);
    }

    private <E extends Enum<E>> E promptChoice(
            String label, E[] values, Function<E, String> displayName) {
        // Numbered choices prevent typo-prone free text; all enum display
        // names can share this one prompt instead of copy-pasting each list.
        out.println(label + ":");
        for (int i = 0; i < values.length; i++) {
            out.println((i + 1) + ". " + displayName.apply(values[i]));
        }
        int choice = prompt(
                label + " choice",
                s -> InputValidator.parseMenuChoice(s, values.length));
        // The menu presents 1-based choices while Java arrays use zero-based indexes.
        return values[choice - 1];
    }

    private void listAnimals(Iterable<RescueAnimal> animals) {
        // Both animal lists use this printer, replacing the original duplicated
        // dog and monkey loops.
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
                // A dedicated type catches only normal end-of-input instead of
                // swallowing unrelated IllegalStateException bugs in run().
                throw new InputEndedException();
            }
            try {
                return parser.apply(in.nextLine());
            } catch (ValidationException e) {
                out.println(e.getMessage());
            }
        }
    }
}
