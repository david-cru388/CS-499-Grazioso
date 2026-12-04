# Grazioso Salvare Rescue Animal System

A Java console app for tracking rescue dogs and monkeys, originally created for
IT-145 in 2022 and enhanced for SNHU's CS 499 capstone.

## Repository layout

- `original/`: the four IT-145 files (`Driver`, `RescueAnimal`, `Dog`, and
  `Monkey`) as submitted, unchanged.
- `enhanced/`: the Maven project containing all three enhancements.
- `docs/`: the before-and-after architecture diagram.

## Enhancements

### E1: Software design

- Split responsibilities into app, UI, service, repository, model, and
  validation packages.
- Use typed fields and enums, plus allowlist validation in both the UI and
  model.
- Repositories assign animal IDs; the service enforces in-service-only
  reservations.
- Add Maven-based JUnit tests.

### E2: Algorithms and data structures

- Add a HashMap repository with ID and name indexes for O(1) average lookups,
  compared with O(n) scans in the in-memory baseline.
- Sort the available-animal report by name and then ID in O(k log k) time.
- Run the same service tests against each repository implementation.

### E3: Databases

- Add a SQLite repository backed by a five-table schema with CHECK and
  foreign-key constraints.
- Save animal and subtype rows in transactions, rolling back if either insert
  fails.
- Use parameterized SQL and an atomic database update for reservations.
- Read the database path from configuration rather than hard-coding it.

## Architecture

![Before and after architecture: one Driver class vs. layered packages](docs/enhancement_1_architecture_before_after.png)

Before: one class did everything. After: each layer has one job and depends
only on the layer below.

## Requirements

- JDK 21 or newer
- Maven 3.9 or newer

## Run the tests

```sh
cd enhanced
mvn test
```

The test suite contains 61 tests.

## Run the app

From `enhanced/`, run:

```sh
GRAZIOSO_DB=./grazioso.db mvn -q compile exec:java -Dexec.mainClass=io.github.davidcru388.grazioso.app.App
```

The Maven exec command was verified with a temporary `GRAZIOSO_DB` path by
launching the app and selecting Quit from the menu.

## Database location

By default, the database is `grazioso.db` in the directory where the app is
run. Override it with the `grazioso.db` system property
(`-Dgrazioso.db=path`) or the `GRAZIOSO_DB` environment variable. A blank
override is ignored. The system property takes precedence when both values
are set. Sample animals are added only when the database is empty. The
repository's `.gitignore` excludes `*.db` files so real data is not committed.

## Security notes

- Allowlist validation in the UI and model rejects values outside the accepted
  input rules.
- Parameterized SQL treats user-provided values as data; database CHECK and
  foreign-key constraints provide defense in depth.
- The UI displays plain error messages without exposing SQL details or stack
  traces.

## Author

David Cruz · SNHU CS 499 Computer Science Capstone · 2026
