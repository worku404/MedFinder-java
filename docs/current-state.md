# MedFinder — Current Project State

This is a learning-oriented snapshot of the repository and its intended final architecture. It distinguishes code that is present from components that are still planned; the architecture diagrams below describe the final target, not a claim that the whole application currently runs.

## 1. Short project summary

MedFinder is a Java console application for Addis Ababa. Its intended purpose is to help a customer find a medicine at a **verified pharmacy**, see stock and price information, check when the stock was last confirmed, and optionally prefer pharmacies in the customer's sub-city. Pharmacists manage a pharmacy and its stock; an administrator verifies pharmacies.

The application is being developed as an OOP course project by five members. The architecture catalogue describes a target of 57 production classes; this checkout currently compiles 31 production Java source files, including one untracked file. The code is divided by responsibility and owner:

| Owner | Main areas |
|---|---|
| P1 — Worku | Application wiring, repository contracts and CSV foundation, text similarity, search, integration |
| P2 — Tensaye | Configuration and AI integration/customer menus |
| P3 — Wubet | Console input/menu foundation, authentication and business services, presentation |
| P4 — Tesnim | Models, enums, exceptions, freshness, pharmacist menu and acceptance testing |
| P5 — Yamsin (also called Yasmin) | Seed data, four file repositories, locality/catalogue services, start/admin menus and test documentation |

## 2. Build and run

### Why Maven

This is a single-module Java 17 project. As the number of packages and Java files grows, compiling them manually in the correct order and supplying libraries/resources is inconvenient. Maven reads `pom.xml` and automates compilation, test execution, dependency handling, and packaging.

The project could be compiled with `javac`, but a full manual build would also need the correct classpath for Gson, test dependencies, resource copying, and JAR manifest. Maven is the repeatable project build method.

| Command | Purpose |
|---|---|
| `mvn clean test` | Removes old build output, compiles production and test sources, then runs the JUnit tests. |
| `mvn clean package` | Runs the build and tests, then creates the runnable package. |
| `java -jar target/medfinder.jar` | Starts the packaged application. |

A **JAR** (Java Archive) is a ZIP-format package containing compiled `.class` files, resources, and metadata. This project uses Maven Shade to include Gson in the runnable JAR and set `medfinder.Main` as its entry point. The `Main` class is currently a placeholder, so the JAR starts but does not yet launch the complete MedFinder workflow.

**Validation at the time this note was written:** `mvn clean test` and `mvn clean package` both succeeded; 47 tests passed. Running the JAR printed `MedFinder placeholder: the project builds and starts.` Maven Shade also reported an overlapping manifest resource while packaging; the package still completed successfully.

## 3. Project structure

```text
MedFinder-java/
├── pom.xml
├── README.md
├── .gitignore
├── docs/
├── src/
│   ├── main/
│   │   ├── java/medfinder/
│   │   └── resources/
│   └── test/java/medfinder/
└── target/                         generated build output; not source
```

### `src/main`

`src/main` contains production code and runtime resources. Maven compiles Java under `src/main/java` and copies files under `src/main/resources` into the build output and packaged JAR.

### `src/main/java/medfinder`

The directory matches the Java package name `medfinder`: source files in its root declare `package medfinder;`; subdirectories become subpackages, for example `medfinder.model` and `medfinder.repository.file`. This gives classes a clear namespace and separates the application into cohesive modules.

#### Root package — `src/main/java/medfinder/`

- `Main.java` — **P1 / Worku. Present, still a placeholder.** It currently prints one line to prove the JAR launches. In the finished program, it is planned to create `AppContext`, start `StartMenu`, and close the console input in a `finally` block.
- `AppContext.java` — **P1 / Worku. Not present yet.** It will be the composition root: create the configuration, repositories, services, AI components and menus, then pass collaborators through constructors. This keeps construction and wiring in one place instead of having each class create its own collaborators.

#### `config/` — `src/main/java/medfinder/config/`

- **Owner: P2 / Tensaye.** The package currently has only `.gitkeep`; `AppConfig.java` is not present.
- `AppConfig` is planned to load local settings and environment overrides, and provide settings such as the data directory, time zone, AI options and search constants. The root-level example settings file is also not present in the current tree. Secrets such as an AI key must not be committed.

#### `console/` — `src/main/java/medfinder/console/`

- **Owner: P3 / Wubet for the shared foundation.** `ConsoleHelper.java` and `Menu.java` are present and merged into `main`.
- `ConsoleHelper` wraps a supplied `Scanner`. It reads and validates integers and text, handles yes/no questions, displays numbered choices, prints aligned tables, and closes the scanner.
- `Menu` is an abstract base class. Its `final run()` method provides the shared loop and ordered exception handling; concrete menus provide a title, options and choice handling.
- **Still planned:** `StartMenu` and `AdministratorMenu` (P5), `CustomerMenu` and `AiModeMenu` (P2), and `PharmacistMenu` (P4). Thus there is a reusable console foundation but not yet a complete user-facing application.

#### `exception/` — `src/main/java/medfinder/exception/`

- **Owner: P4 / Tesnim.** Present: `MedFinderException`, `ValidationException`, `AuthorizationException`, `NotFoundException`, and `DataStorageException`.
- These unchecked exceptions describe domain failures: invalid data/state, authorization problems, missing records, or storage failures. `MedFinderException` is the project base class.
- `DataStorageException` is used by file repositories to wrap checked I/O failures while keeping storage errors out of menu and business-rule code.
- **Still planned:** `AiServiceException` (P2), used by the production AI integration.

#### `logic/` — `src/main/java/medfinder/logic/`

Logic classes perform calculations or security operations rather than reading the keyboard or printing screens.

- `FreshnessClassifier.java` — **P4 / Tesnim. Present.** Calculates `FRESH`, `AGING`, or `STALE` from a stock confirmation time and a supplied current time. It uses `Freshness` and `ValidationException`.
- `PasswordHasher.java` — **P3 / Wubet. Present.** Creates salted SHA-256 password hashes and verifies a password against the stored salt/hash. It does not depend on repository or menu code.
- `TextSimilarity.java` — **P1 / Worku. Present in the working tree but currently untracked.** Normalizes names, computes Levenshtein distance with a 2D array, and produces relevance scores for search and sub-city matching. The corresponding `TextSimilarityTest.java` is not present in the current tree.

#### `model/` — `src/main/java/medfinder/model/`

- **Owner: P4 / Tesnim.** Present: `Role`, `PharmacyStatus`, `Freshness`, `MatchLevel`, `Location`, `User`, `Pharmacist`, `Administrator`, `Medicine`, `Pharmacy`, and `StockRecord`.
- These are the domain vocabulary and business-state objects. For example, `Pharmacist` and `Administrator` are kinds of `User`; `Pharmacy` controls its verification-state transitions; and `StockRecord` stores quantity, price and its last-confirmed time.
- Model classes may use the project exceptions for invalid state but should not read files, access the console, or depend on repositories.
- **Still planned:** `SearchResult` (P1), an immutable object describing one search result.

#### `repository/` — `src/main/java/medfinder/repository/`

- **Owner: P1 / Worku.** Present: five storage interfaces—`UserRepository`, `PharmacyRepository`, `MedicineRepository`, `StockRepository`, and `LocalityRepository`.
- A repository interface says what the application can ask storage to do without deciding whether storage is CSV, a database, or another implementation. This is why services should depend on these interfaces rather than on CSV details.

| Interface | Main operations in the current contract |
|---|---|
| `UserRepository` | Find by ID or email; list users; save/replace a user; get the next ID. |
| `PharmacyRepository` | Find by ID, owner or licence; list by status; save; get the next ID. |
| `MedicineRepository` | Find by ID; list active medicines. |
| `StockRepository` | List by pharmacy or medicine; find one pharmacy/medicine record; save, delete, or save a group. |
| `LocalityRepository` | List districts for a region; check whether a district exists in a region. |

For example, `PharmacyRepository.findByLicence(...)` defines the operation the business layer needs. The concrete repository is responsible for finding the pharmacy in its chosen storage format. The service can then keep the same contract if the storage implementation changes.

#### `repository/file/` — `src/main/java/medfinder/repository/file/`

- **P1 / Worku. Present:** `CsvFile.java`, `RowMapper.java`, and `FileUserRepository.java`.
- `CsvFile` handles the low-level CSV read/write mechanics. It reads rows by column header and writes files safely; it reports `IOException` to its caller.
- `RowMapper<T>` converts between a row of strings and a model object. Its `mapAll` helper maps valid rows and skips malformed rows with a warning.
- `FileUserRepository` is the first concrete repository. It implements both `UserRepository` and `RowMapper<User>`, uses `CsvFile`, maps role values to `Pharmacist` or `Administrator`, and translates I/O failures to `DataStorageException`.
- **P5 / Yamsin still needs to add:** `FilePharmacyRepository`, `FileStockRepository`, `FileMedicineRepository`, and `FileLocalityRepository`.
- **P1 / Worku still needs to add:** `SeedDataCopier`, which will copy packaged sample files into the working data directory on first start and convert stock `ageHours` values to actual confirmation times.

#### `service/` — `src/main/java/medfinder/service/`

- The folder currently has only `.gitkeep`; no production service classes are present.
- Services are planned to hold use cases and business rules. They coordinate models, pure logic and repository interfaces, but do not print UI text or handle file formats directly.
- Planned services and owners: P3 — `Session`, `AuthService`, `PharmacyService`, `InventoryService`; P5 — `LocalityService`, `CatalogueService`; P1 — `SearchService`.
- The services will depend on the repository interfaces above, plus the relevant models, exceptions and logic classes. For example, `SearchService` will use medicine, stock, pharmacy repositories, `TextSimilarity`, and `FreshnessClassifier` through their contracts.

#### `ai/` — `src/main/java/medfinder/ai/`

- **Owner: P2 / Tensaye.** `GeminiConnectionTest.java` is present as the T22 proof-of-concept for making an LLM request. It demonstrates connectivity; it is not the finished AI search feature. P2's instructions describe the T22 program as throwaway and say to keep it outside `src/`; review its location before the final release.
- **Still planned:** `LlmClient`, `HttpLlmClient`, `PromptBuilder`, `AiResponseParser`, `AiOutcome`, and `AiAssistantService`. `AiServiceException` is also planned in the exception package. The prompt resource `src/main/resources/ai/system-prompt.txt` is not present yet.
- In the target architecture the AI menu calls `AiAssistantService`; that service uses an LLM client and a parser, then the menu connects interpreted keywords to the normal `SearchService`. AI code must not access repositories directly.

### `src/main/resources`

This folder contains non-Java runtime data that Maven copies to the build output and JAR.

- `seed/` contains five current sample CSV files: `localities.csv` (11 rows), `pharmacies.csv` (12), `users.csv` (13), `medicines.csv` (40), and `stock.csv` (30). They are data files, not Java source.
- `ai/` currently has only `.gitkeep`; the production system prompt has not been added.
- **Schema issue to resolve:** the current `pharmacies.csv` header includes `woreda`, but the current HLD schema is sub-city-only and does not include that column. Align the seed header with the agreed SRS/HLD schema before implementing the pharmacy repository.

### `src/test/java/medfinder`

Tests are development-time checks, not production code and not part of the instructor-facing demonstration. The current tree contains:

- `logic/FreshnessClassifierTest.java`
- `model/LocationTest.java`
- `model/PharmacyTest.java`
- `repository/file/CsvFileTest.java`
- `repository/file/NumberRowMapper.java` (test helper)
- `repository/file/RowMapperTest.java`

There is currently no `TextSimilarityTest.java`, despite the T17 plan calling for one. The successful 47-test run therefore validates the tests currently in the repository, not the new `TextSimilarity` implementation.

## 4. Architecture: why the folders depend on each other

The design separates user interaction, business rules, calculations, and data access. This keeps a menu from implementing pharmacy rules and keeps a service from parsing CSV directly.

```mermaid
flowchart TD
    User[Customer, pharmacist, or administrator] --> Console[Console menus and ConsoleHelper]
    Console --> Services[Business services]
    Console --> AI[AI menu and AI service]
    Services --> Logic[Text similarity and freshness logic]
    Services --> Models[Domain models]
    Services --> RepoAPI[Repository interfaces]
    AI --> LLMContract[LlmClient contract]
    AI --> Search[SearchService for interpreted keywords]
    Search --> RepoAPI
    RepoAPI --> FileRepos[CSV repository implementations]
    FileRepos --> Csv[CsvFile and RowMapper]
    Csv --> Data[Working CSV files]
    Seed[Packaged seed resources] --> Copier[SeedDataCopier on first run]
    Copier --> Data
    Wire[AppContext] -. creates and connects .-> Console
    Wire -. creates and connects .-> Services
    Wire -. creates and connects .-> AI
    Wire -. creates and connects .-> RepoAPI
```

This is the **target** architecture. At present, `Main` only prints its placeholder line; `AppContext`, services, concrete role menus and most repositories are still missing, so a real customer-to-search flow is not wired yet.

### Repository abstraction example

```mermaid
flowchart TD
    Search[SearchService] --> MedicineContract[MedicineRepository]
    Search --> StockContract[StockRepository]
    Search --> PharmacyContract[PharmacyRepository]
    MedicineContract --> MedicineFile[FileMedicineRepository planned]
    StockContract --> StockFile[FileStockRepository planned]
    PharmacyContract --> PharmacyFile[FilePharmacyRepository planned]
    MedicineFile --> Csv[CsvFile]
    StockFile --> Csv
    PharmacyFile --> Csv
    Csv --> Files[medicines.csv, stock.csv, pharmacies.csv]
```

The important point is that `SearchService` depends on repository **interfaces**. It should not know how CSV headers are parsed. The planned concrete file repositories implement those interfaces; later, another storage implementation could replace them without rewriting the search rules, provided it honors the same contracts.

## 5. Intended end-to-end data flow

1. In the finished start-up, `Main` creates `AppContext` and starts `StartMenu`.
2. `AppContext` loads configuration and wires dependencies. `SeedDataCopier` creates working CSV files from the packaged seed resources on first run.
3. File repositories use `CsvFile` and `RowMapper` to read rows and turn them into model objects held in memory.
4. A menu gathers input through `ConsoleHelper` and calls the correct service. It does not access CSV files directly.
5. The service checks business rules, calls pure logic when needed, and reads or changes data through repository interfaces.
6. The concrete file repository persists changes to the working CSV files. Search reads active medicines and stock, excludes unverified pharmacies, calculates freshness and relevance, then orders results.
7. The menu prints the returned information. If an AI search is implemented, it produces search keywords and hands them to the normal search flow; it does not invent stock or pharmacy data.

**Current behavior:** the first step is not implemented yet. Running the JAR only prints the placeholder message. The resource files and lower-level foundations exist, but no complete service/repository/menu wiring is present.

## 6. What is implemented versus still needing verification

### Present in the current working tree

The current local source includes the application configuration and composition root, seed-data copying, CSV repositories, services, customer/pharmacist/administrator/AI menus, and a real `Main` startup. The seed copier converts the sample stock `ageHours` into confirmation timestamps when initializing working data. The AI interpretation contract now includes a short `message` for friendly acknowledgements, greetings, MedFinder capability questions, and brief refusals; medicine search still uses validated keywords and sub-city data.

Documentation now includes an acceptance-test worksheet, user manual, presentation outline, and demonstration script. The acceptance worksheet has blank actual-result fields; it is not evidence that the manual acceptance scenarios have passed.

**Git caveat:** these files are in the current working tree, but many appear as untracked or modified in Git. Do not assume they are committed, pushed, or available from a clean clone yet.

### Still requiring team or release verification

- Execute and record the SRS acceptance scenarios in `docs/test-cases.md` on a clean, disposable data directory.
- Verify AI behavior against the real provider from the intended presentation machine; local stub tests are not live-provider verification.
- Run a clean-clone check after the current changes have been committed and pushed.
- Perform cross-computer acceptance checks, review any failures, and rehearse the final presentation.
- Complete release review and any required version tag/submission. No commit or release tag was created as part of this work.

## 7. Current branch and validation notes

- Current checked-out branch: `feature/preserve-local-work`. The current AI-message and test updates are uncommitted; GitHub does not receive them until they are committed and pushed.
- `mvn -Dtest=MenuTest test`: 2 menu regression tests passed.
- `mvn -Dtest=AiContractsTest,AiResponseParserTest,AiAssistantServiceTest test`: 17 focused AI tests passed.
- `mvn test`: 135 tests passed, 0 failures, 0 errors (31 Dec 2026).
- The latest `mvn clean package` attempt stopped in the Maven clean phase because Windows could not delete `target/medfinder.jar`. The AI-message changes are tested but not yet packaged into a refreshed jar; close any running MedFinder process and rerun the package command.
- An earlier packaged-jar smoke test verified seed copying and anonymous typo search. It predates the new AI-message contract.
- No full manual acceptance run, real AI provider request, clean-clone check, cross-computer test, or presentation rehearsal is claimed here.
