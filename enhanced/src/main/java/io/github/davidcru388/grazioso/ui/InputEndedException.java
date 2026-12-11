/*
 * File:     InputEndedException.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 * Date:     2026-12-11
 * Version:  1.0
 *
 * Purpose:
 *   Reports that the console input stream ended normally.
 *
 * Design notes:
 *   A dedicated exception lets the menu exit quietly when input reaches the end
 *   without swallowing unrelated programming errors.
 */

package io.github.davidcru388.grazioso.ui;

public class InputEndedException extends RuntimeException {
    public InputEndedException() {
        super("Input ended.");
    }
}
