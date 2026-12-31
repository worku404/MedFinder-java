# MedFinder Presentation Outline (Draft)

**Target length:** about 10 minutes, matching the suggested order in `04-implementation-plan.md`.

This is a speaker/slide outline, not a claim that a live presentation has been rehearsed. Keep the slides focused on behavior and the OOP concepts actually used in production code. Do not present unit tests as user-facing product features.

## Slide 1 — The problem and the goal (about 1 minute)

- Patients can waste time travelling to pharmacies that do not have the needed medicine.
- MedFinder helps people compare medicine stock, price, pharmacy location, and confirmation freshness before travelling.
- Scope: command-line Java application and bundled Addis Ababa sample data.

## Slide 2 — What a customer can do (about 1 minute)

- Search without registering or logging in.
- Correct approximate/misspelled medicine names.
- See quantity, price, sub-city, match level, and Fresh/Aging/Stale labels.
- Use optional AI request interpretation only to find medicines; it is not a medical-advice feature.

## Slide 3 — Architecture and data flow (about 1.5 minutes)

Show a compact diagram with these layers:

```mermaid
flowchart TD
    Console[Console menus] --> Services[Application services]
    Services --> Logic[Search and freshness logic]
    Services --> Contracts[Repository interfaces]
    Contracts --> Csv[CSV repository implementations]
    Csv --> WorkingData[Local working CSV data]
    Startup[Main and AppContext] --> Console
    Startup --> Services
    Ai[AI interpretation adapter] --> Services
```

Explain that repository interfaces separate services from file-based persistence and that AI interpretation feeds the normal search flow rather than directly claiming stock availability.

## Slide 4 — Short live workflow: pharmacy verification and stock (about 2 minutes)

- Use the isolated/reset demonstration data.
- Register/login as a pharmacist and register a pharmacy; point out Pending status.
- Log in as administrator and approve it.
- Return to pharmacist, add one active medicine with a quantity and price.
- Explain that pending or rejected pharmacies are excluded from customer results.

**Fallback:** if the setup takes too long, use an already seeded Verified pharmacy and explain the approval path with the menus/code.

## Slide 5 — Short live customer search (about 2 minutes)

- Return to the start menu and enter as an anonymous customer.
- Search with a typo such as `amoxcillin`.
- Show result details and explain freshness labels.
- Set Bole as the sub-city and show same-sub-city prioritization; clear it afterward.
- If sample zero-quantity data is visible for the chosen query, explain its out-of-stock label.

## Slide 6 — AI mode and limits (about 1 minute)

- If a key, internet connection, and provider are verified on the presentation machine: try `I need amoxicillin and paracetamol, I live in Bole`, then a medical-advice question to show the fixed refusal.
- Otherwise, show the AI configuration status and demonstrate ordinary search. Do not fake a live provider response.
- State that no real medical recommendation is generated.

## Slide 7 — OOP and implementation summary (about 1 minute)

Use concrete code examples from the final reviewed branch:

- Encapsulation and validation in domain models.
- Interfaces and polymorphism at the repository boundary.
- Services coordinating domain operations.
- Exceptions for validation and persistence failures.
- Composition in `AppContext` to assemble the application.

Only claim concepts that are visible in the committed production code.

## Slide 8 — Limits and next steps (about 30 seconds)

- Data is local CSV persistence for a classroom prototype.
- AI needs a private key and a working network/provider.
- Availability information can become stale; users should call the pharmacy before travelling.
- Summarize what was verified on the actual presentation computer and identify any acceptance scenarios not run.
