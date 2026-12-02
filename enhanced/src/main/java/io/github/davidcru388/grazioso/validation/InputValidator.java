/*
 * File:     InputValidator.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 * Date:     2026-11-10
 * Version:  1.0
 *
 * Purpose:
 *   Provides validation and parsing for values entered into the
 *   rescue animal application.
 *
 * Design notes:
 *   Enforces input rules and reports invalid values through
 *   ValidationException instead of returning defaults or exposing parse errors.
 * 
 */

package io.github.davidcru388.grazioso.validation;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

import io.github.davidcru388.grazioso.model.RescueAnimal;

public final class InputValidator {
    // Allowlist validation defines exactly which ASCII characters are allowed.
    // This rejects everything else instead of trying to sanitize it
    private static final Pattern TEXT_PATTERN = Pattern.compile("[A-Za-z '-]{1,40}");

    // Utility class: all behavior is exposed through static methods.
    private InputValidator() {
    }

    public static int parseAge(String input) {
        // Use the shared model limits so the validator and constructors always agree on the age rules.
        return parseIntInRange(input, "Age", RescueAnimal.MIN_AGE, RescueAnimal.MAX_AGE);
    }

    public static int parseMenuChoice(String input, int max) {
        return parseIntInRange(input, "Menu choice", 1, max);
    }

    public static int parseId(String input) {
        //Because repository IDs are assigned automatically, any positive number up to Java's maximum limit is allowed.
        return parseIntInRange(input, "ID", 1, Integer.MAX_VALUE);
    }

    private static int parseIntInRange(String input, String fieldName, int min, int max) {
        if (input == null || input.isBlank()) {
            throw new ValidationException(fieldName + " is required.");
        }

        int value;
        try {
            value = Integer.parseInt(input.strip());
        } catch (NumberFormatException e) {
            // Replaces Java's parsing errormessage with a concise message for the user.
            throw new ValidationException(fieldName + " must be a whole number.");
        }

        return requireInRange(value, fieldName, min, max);
    }

    public static boolean parseYesNo(String input) {
        if (input == null || input.isBlank()) {
            throw new ValidationException("A yes or no answer is required.");
        }

        String answer = input.strip();
        // Accept true/false because the original program used those responses.
        if (answer.equalsIgnoreCase("yes") || answer.equalsIgnoreCase("y")
                || answer.equalsIgnoreCase("true")) {
            return true;
        }
        if (answer.equalsIgnoreCase("no") || answer.equalsIgnoreCase("n")
                || answer.equalsIgnoreCase("false")) {
            return false;
        }
        throw new ValidationException("Answer must be yes or no.");
    }

    public static double parseMeasurement(String input, String fieldName, double min, double max) {
        if (input == null || input.isBlank()) {
            throw new ValidationException(fieldName + " is required.");
        }

        double measurement;
        try {
            measurement = Double.parseDouble(input.strip());
        } catch (NumberFormatException e) {
            // Keep parsing errors out of user-facing errors.
            throw new ValidationException(fieldName + " must be a number.");
        }

        return requireInRange(measurement, fieldName, min, max);
    }

    public static LocalDate parseDate(String input) {
        if (input == null || input.isBlank()) {
            throw new ValidationException("Date is required.");
        }

        LocalDate date;
        try {
            // A fixed ISO format avoids ambiguous dates such as 03/04.
            date = LocalDate.parse(input.strip());
        } catch (DateTimeParseException e) {
            // Give callers a stable, readable message instead of the parser's details.
            throw new ValidationException("Date must use yyyy-MM-dd format.");
        }

        if (date.isAfter(LocalDate.now())) {
            throw new ValidationException("Date cannot be in the future.");
        }
        return date;
    }

    public static String validateName(String input) {
        return validateText(input, "Name");
    }

    public static String validateText(String input, String fieldName) {
        if (input == null || input.isBlank()) {
            throw new ValidationException(fieldName + " is required.");
        }

        String text = input.strip();
        // matches() checks the entire text, so a valid prefix cannot hide extra input.
        // This checks the entire input to make sure no extra characters sneak in, and requires at least 
        // one actual letter so it does not accept just spaces, hyphens, or apostrophes.
        if (!TEXT_PATTERN.matcher(text).matches()
                || text.codePoints().noneMatch(Character::isLetter)) {
            throw new ValidationException(
                    fieldName + " must contain 1 to 40 letters, spaces, apostrophes, or hyphens.");
        }
        return text;
    }

    public static double requireInRange(double value, String fieldName, double min, double max) {
        // NaN makes every range comparison false, so check for it directly before
        // range checking.
        if (Double.isNaN(value) || value < min || value > max) {
            throw new ValidationException(
                    fieldName + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

    public static int requireInRange(int value, String fieldName, int min, int max) {
        if (value < min || value > max) {
            throw new ValidationException(
                    fieldName + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

}