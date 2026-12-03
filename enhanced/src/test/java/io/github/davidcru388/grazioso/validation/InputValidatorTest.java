/*
 * File:     InputValidatorTest.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 * Date:     2026-11-10
 * Version:  1.0
 *
 * Purpose:
 *   Tests valid and invalid input handling by the application's input validator.
 *
 * Design notes:
 *   Tests both valid limits and typical errors without relying on a specific date.
 * 
 */

package io.github.davidcru388.grazioso.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class InputValidatorTest {

    @Test
    void acceptsAgeBoundaries() {
        // The allowed age range is from 0 to 30, including both 0 and 30.
        assertEquals(0, InputValidator.parseAge("0"));
        assertEquals(30, InputValidator.parseAge("30"));
    }

    @Test
    void rejectsAgeOutsideRange() {
        // One value below and one value above the same age bounds are rejected.
        assertThrows(ValidationException.class, () -> InputValidator.parseAge("-1"));
        assertThrows(ValidationException.class, () -> InputValidator.parseAge("31"));
    }

    @Test
    void rejectsInvalidAgeText() {
        ValidationException exception = assertThrows(
                ValidationException.class, () -> InputValidator.parseAge("abc"));
        assertEquals("Age must be a whole number.", exception.getMessage());
        assertThrows(ValidationException.class, () -> InputValidator.parseAge(" "));
        assertThrows(ValidationException.class, () -> InputValidator.parseAge(null));
    }

    @Test
    void acceptsMenuChoiceBoundaries() {
        assertEquals(1, InputValidator.parseMenuChoice("1", 6));
        assertEquals(6, InputValidator.parseMenuChoice("6", 6));
        assertEquals(7, InputValidator.parseMenuChoice("7", 7));
    }

    @Test
    void rejectsInvalidMenuChoices() {
        assertThrows(ValidationException.class, () -> InputValidator.parseMenuChoice("0", 6));
        assertThrows(ValidationException.class, () -> InputValidator.parseMenuChoice("3", 2));
        assertThrows(ValidationException.class, () -> InputValidator.parseMenuChoice("q", 6));
    }

    @Test
    void parsesYesNoAndBooleanWords() {
        assertTrue(InputValidator.parseYesNo("yes"));
        assertTrue(InputValidator.parseYesNo("y"));
        assertTrue(InputValidator.parseYesNo("TRUE"));
        assertFalse(InputValidator.parseYesNo("no"));
        assertFalse(InputValidator.parseYesNo("n"));
        assertFalse(InputValidator.parseYesNo("False"));
    }

    @Test
    void rejectsInvalidYesNoInput() {
        assertThrows(ValidationException.class, () -> InputValidator.parseYesNo("maybe"));
        assertThrows(ValidationException.class, () -> InputValidator.parseYesNo(null));
    }

    @Test
    void acceptsPositiveMeasurements() {
        assertEquals(25.6, InputValidator.parseMeasurement("25.6", "Weight", 0.1, 100.0), 0.0001);
        assertEquals(1.0, InputValidator.parseMeasurement(" 1 ", "Height", 0.1, 100.0), 0.0001);
    }

    @Test
    void rejectsInvalidMeasurements() {
        assertThrows(ValidationException.class,
                () -> InputValidator.parseMeasurement("abc", "Weight", 0.1, 100.0));
        assertThrows(ValidationException.class,
                () -> InputValidator.parseMeasurement("0", "Weight", 0.1, 100.0));
        assertThrows(ValidationException.class,
                () -> InputValidator.parseMeasurement("-1", "Weight", 0.1, 100.0));
        assertThrows(ValidationException.class,
                () -> InputValidator.parseMeasurement("100.1", "Weight", 0.1, 100.0));
    }

    @Test
    void parsesTodayAndPastDates() {
        LocalDate today = LocalDate.now();
        assertEquals(today, InputValidator.parseDate(today.toString()));
        assertEquals(LocalDate.of(2020, 2, 3), InputValidator.parseDate("2020-02-03"));
    }

    @Test
    void rejectsMalformedAndFutureDates() {
        assertThrows(ValidationException.class, () -> InputValidator.parseDate("02-03-2020"));
        assertThrows(ValidationException.class,
                () -> InputValidator.parseDate(LocalDate.now().plusDays(1).toString()));
    }

    @Test
    void acceptsNamesAndStripsWhitespace() {
        // 40 characters is the accepted name limit and whitespace is removed.
        assertEquals("Anne-Marie O'Neil", InputValidator.validateName(" Anne-Marie O'Neil "));
        assertEquals("A".repeat(40), InputValidator.validateName("A".repeat(40)));
    }

    @Test
    void rejectsInvalidNames() {
        // Reject empty text, digits, accented letters, punctuation-only input,
        // and control characters while allowing 40-character names.
        assertThrows(ValidationException.class, () -> InputValidator.validateName(""));
        assertThrows(ValidationException.class, () -> InputValidator.validateName("Name123"));
        assertThrows(ValidationException.class, () -> InputValidator.validateName("Björn"));
        assertThrows(ValidationException.class, () -> InputValidator.validateName("-"));
        assertThrows(ValidationException.class, () -> InputValidator.validateName("' '"));
        assertThrows(ValidationException.class, () -> InputValidator.validateName("Rex\u0007"));
        assertThrows(ValidationException.class,
                () -> InputValidator.validateName("A".repeat(41)));
        assertThrows(ValidationException.class, () -> InputValidator.validateName(null));
    }

    @Test
    void requireInRangeValidatesDoubleBounds() {
        assertEquals(1.0, InputValidator.requireInRange(1.0, "Weight", 1.0, 250.0), 0.0001);
        assertEquals(250.0, InputValidator.requireInRange(250.0, "Weight", 1.0, 250.0), 0.0001);
        assertThrows(ValidationException.class,
                () -> InputValidator.requireInRange(0.9, "Weight", 1.0, 250.0));
        assertThrows(ValidationException.class,
                () -> InputValidator.requireInRange(250.1, "Weight", 1.0, 250.0));
        assertThrows(ValidationException.class,
                () -> InputValidator.requireInRange(Double.NaN, "Weight", 1.0, 250.0));
    }

    @Test
    void requireInRangeValidatesIntBounds() {
        assertEquals(0, InputValidator.requireInRange(0, "Age", 0, 30));
        assertEquals(30, InputValidator.requireInRange(30, "Age", 0, 30));
        assertThrows(ValidationException.class,
                () -> InputValidator.requireInRange(-1, "Age", 0, 30));
        assertThrows(ValidationException.class,
                () -> InputValidator.requireInRange(31, "Age", 0, 30));
    }

    @Test
    void validatesTextFieldWithSpecificMessage() {
        assertEquals("German Shepherd",
                InputValidator.validateText(" German Shepherd ", "Breed"));
        ValidationException exception = assertThrows(
                ValidationException.class,
                () -> InputValidator.validateText("Lab123", "Breed"));

        assertEquals(
                "Breed must contain 1 to 40 letters, spaces, apostrophes, or hyphens.",
                exception.getMessage());
    }

}