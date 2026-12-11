/*
 * File:     MonkeyTest.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 * Date:     2026-12-11
 * Version:  1.0
 *
 * Purpose:
 *   Tests that Monkey validates its species-specific model limits.
 *
 * Design notes:
 *   Each test varies one valid base value to protect a specific model rule.
 */

package io.github.davidcru388.grazioso.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import io.github.davidcru388.grazioso.validation.ValidationException;
import org.junit.jupiter.api.Test;

class MonkeyTest {

    private Monkey monkeyWith(
            double weightLb,
            MonkeySpecies species,
            double tailLengthIn,
            double heightIn,
            double bodyLengthIn) {
        return new Monkey(
                "Tami",
                Gender.FEMALE,
                2,
                weightLb,
                LocalDate.of(2020, 3, 10),
                "United States",
                TrainingStatus.PHASE_I,
                false,
                "United States",
                species,
                tailLengthIn,
                heightIn,
                bodyLengthIn);
    }

    private Monkey validMonkeyWithWeight(double weightLb) {
        return monkeyWith(
                weightLb,
                MonkeySpecies.MARMOSET,
                10.0,
                20.0,
                18.0);
    }

    @Test
    void acceptsWeightAtBothLimits() {
        // The species-specific weight range must accept both inclusive boundaries.
        assertEquals(
                Monkey.MIN_WEIGHT_LB,
                validMonkeyWithWeight(Monkey.MIN_WEIGHT_LB).getWeightLb(),
                0.0001);
        assertEquals(
                Monkey.MAX_WEIGHT_LB,
                validMonkeyWithWeight(Monkey.MAX_WEIGHT_LB).getWeightLb(),
                0.0001);
    }

    @Test
    void rejectsWeightJustOutsideLimits() {
        // Small values outside the monkey weight limits prove validation catches boundary mistakes.
        // The species-specific limit is intentional: a 61-lb animal can be a
        // valid dog but is outside the realistic range for a monkey.
        assertThrows(
                ValidationException.class,
                () -> validMonkeyWithWeight(Monkey.MIN_WEIGHT_LB - 0.05));
        assertThrows(
                ValidationException.class,
                () -> validMonkeyWithWeight(Monkey.MAX_WEIGHT_LB + 0.1));
    }

    @Test
    void rejectsNullSpecies() {
        // A monkey needs a known species so the database and model can store it consistently.
        assertThrows(
                ValidationException.class,
                () -> monkeyWith(10.0, null, 10.0, 20.0, 18.0));
    }

    @Test
    void acceptsTailLengthAtBothLimits() {
        // Tail measurements must include the accepted minimum and maximum.
        Monkey minimum = monkeyWith(
                10.0,
                MonkeySpecies.MARMOSET,
                Monkey.MIN_TAIL_LENGTH_IN,
                20.0,
                18.0);
        Monkey maximum = monkeyWith(
                10.0,
                MonkeySpecies.MARMOSET,
                Monkey.MAX_TAIL_LENGTH_IN,
                20.0,
                18.0);

        assertEquals(Monkey.MIN_TAIL_LENGTH_IN, minimum.getTailLengthIn(), 0.0001);
        assertEquals(Monkey.MAX_TAIL_LENGTH_IN, maximum.getTailLengthIn(), 0.0001);
    }

    @Test
    void rejectsTailLengthJustOutsideLimits() {
        // Tail measurements immediately outside the range prove the limits are enforced.
        assertThrows(ValidationException.class,
                () -> monkeyWith(
                        10.0,
                        MonkeySpecies.MARMOSET,
                        Monkey.MIN_TAIL_LENGTH_IN - 0.1,
                        20.0,
                        18.0));
        assertThrows(ValidationException.class,
                () -> monkeyWith(
                        10.0,
                        MonkeySpecies.MARMOSET,
                        Monkey.MAX_TAIL_LENGTH_IN + 0.1,
                        20.0,
                        18.0));
    }

    @Test
    void rejectsHeightOrBodyLengthOutOfRange() {
        // Independent height and body-length checks prevent invalid monkey dimensions.
        assertThrows(ValidationException.class,
                () -> monkeyWith(
                        10.0,
                        MonkeySpecies.MARMOSET,
                        10.0,
                        Monkey.MIN_HEIGHT_IN - 0.1,
                        18.0));
        assertThrows(ValidationException.class,
                () -> monkeyWith(
                        10.0,
                        MonkeySpecies.MARMOSET,
                        10.0,
                        20.0,
                        Monkey.MAX_BODY_LENGTH_IN + 0.1));
    }

    @Test
    void usesMonkeyAnimalType() {
        // The monkey model must report the animal type used by database mapping and validation.
        assertEquals(AnimalType.MONKEY, validMonkeyWithWeight(10.0).getType());
    }
}
