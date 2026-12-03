/*
 * File:     ValidationException.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 * Date:     2026-11-10
 * Version:  1.0
 *
 * Purpose:
 *   Represents invalid user input with a clear, user-facing message.
 *
 * Design notes:
 *   Rejects invalid input with a clear, simple error message instead of confusing technical details.
 * 
 */

package io.github.davidcru388.grazioso.validation;

// This is unchecked so constructors and parsers can report invalid input without
// forcing every caller to handle it. It means the user provided bad input,
// whereas RepositoryException means the database or storage failed.
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}