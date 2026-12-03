/*
 * File:     InputEndedException.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 * Version:  1.1
 *
 * Purpose:
 *   Reports that the console input stream ended normally.
 *
 * Design notes:
 *   A dedicated unchecked exception lets the menu exit quietly for EOF or piped
 *   input without swallowing unrelated IllegalStateException bugs.
 */

package io.github.davidcru388.grazioso.ui;

public class InputEndedException extends RuntimeException {
    public InputEndedException() {
        super("Input ended.");
    }
}
