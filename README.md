# Microfinance Loan Tracker

A ScalaFX desktop application for community lenders working toward **UN SDG 1: No Poverty**. It helps staff register borrowers, issue responsibly sized loans, record repayments, and identify loans that need early support.

## Features

1. **Borrowers** — register a name, unique ID, contact detail, and income bracket.
2. **Loans** — issue either a MicroBusiness loan or an Emergency loan. The products calculate interest differently.
3. **Repayments** — record a payment, persist it, and immediately see the updated balance and repayment schedule.
4. **Dashboard** — view total disbursed, total repaid, active balance, and at-risk loans.

## Requirements

- JDK 21
- sbt 1.9 or later
- Internet access for the first dependency download

## Run

```text
sbt clean compile
sbt run
```

The application stores its data in `src/main/resources/borrowers.csv`,
`src/main/resources/loans.csv`, and `src/main/resources/officers.csv`.
Those files are loaded again when the application restarts.

A seed `officers.csv` with sample loan officers is included in
`src/main/resources/`, so the Loans screen has an officer to assign
without any manual setup.

## Design notes

`Loan` is a sealed trait with `MicroBusinessLoan` and `EmergencyLoan` subclasses. `Repository[ItemType]` demonstrates generic, immutable collection management. ScalaFX `ObjectProperty` and `ObservableBuffer` keep the UI reactive while the domain objects use immutable case-class copies.

## AI-use summary

AI was used as a development assistant for brainstorming, ScalaFX refactoring, and compile-error diagnosis. Each assisted code block is tagged with an `ai-assisted` log number; the corresponding details belong in `ai/interaction_log.md`.

## Third-party citations

- ScalaFX: https://github.com/scalafx/scalafx — BSD 3-Clause License.
- OpenJFX: https://openjfx.io/ — GPL v2 with the Classpath Exception.
