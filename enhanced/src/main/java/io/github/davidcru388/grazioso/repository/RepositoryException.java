/*
 * File:     RepositoryException.java
 * Project:  CS-499-Grazioso
 * Author:   David Cruz
 * Date:     2026-11-24
 * Version:  1.0
 *
 * Purpose:
 *   Reports storage failures without exposing JDBC details to service callers.
 *
 * Design notes:
 *   Wraps SQLException so the service and UI do not depend on JDBC, and user
 *   facing errors do not reveal SQL details.
 */

package io.github.davidcru388.grazioso.repository;

// Separate from validation failures: this means storage failed, not that user
// input was invalid. It is unchecked so repository implementations do not force
// JDBC or other storage details into every service and UI method signature.
public class RepositoryException extends RuntimeException {
    public RepositoryException(String message, Throwable cause) {
        // Keep the SQLException as the cause for developer diagnosis while the
        // UI receives only the plain, user-facing message.
        super(message, cause);
    }
}