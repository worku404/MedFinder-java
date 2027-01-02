# MedFinder User Manual

## 1. What MedFinder does

MedFinder is a Java command-line application for Addis Ababa. A customer can search the sample pharmacy data for medicines, compare price and quantity, see when stock was last confirmed, and optionally prioritize pharmacies in a selected sub-city. AI mode can interpret a medicine-finding request and then uses MedFinder's normal search; it is not a medical-advice tool.

## 2. Requirements and first launch

Install Java 17 or later and Maven 3.8 or later. From the project root:

```text
mvn clean package
java -jar target/medfinder.jar
```

The first launch creates the configured working-data directory (default: `data/`) and copies the bundled sample CSV files into it. Later launches use those working files, so supported changes persist across restarts. Run the jar from the project root so the default `config/` and seed resources are available.

To create a local settings file, copy `config/config.properties.example` to `config/config.properties` only if you do not already have one. The application can also use defaults when the local file is absent. Local settings and API keys must not be committed.

## 3. Start menu

The start menu provides:

1. **Find medicines** — open public customer functions without an account.
2. **Login** — sign in as an administrator or pharmacist.
3. **Register as a pharmacist** — create a pharmacist account. A pharmacy is registered separately after logging in.
4. **Exit** — close MedFinder.

Enter the number shown for an option. Invalid numeric input is rejected and requested again. Text prompts require a value unless marked optional.

## 4. Customer functions (no login required)

Choose **Find medicines** at the start menu.

### Search by medicine name

Choose search, enter the medicine name, and inspect the results table. It can show medicine, pharmacy, sub-city, address, price in Birr, quantity, optional location match, and freshness label. Search accepts approximate spelling; if no results appear, try the generic name or a shorter spelling.

- A positive quantity is shown as a number.
- A zero-quantity record is shown as `Out of stock (0)` and should not be treated as available stock.
- Freshness is based on the record's last-confirmed time: Fresh is under 12 hours, Aging is 12 through under 48 hours, and Stale is 48 hours or more.
- Search results are informational. Contact the pharmacy to confirm availability before travelling.

### Set or clear a sub-city

Choose **Set sub-city**, then select one of the configured sub-cities. Searches show match labels and prioritize in-stock results from that sub-city. Choose **Clear sub-city** to remove the location preference and labels. Leaving the customer menu also clears the session location.

### Browse the catalogue

Choose **Browse medicine catalogue** to see active medicines and their strength, dosage form, category, and prescription-required indicator. This lists the catalogue; it does not indicate that every medicine is currently in stock.

### AI medicine-search mode

Choose **AI mode**, then interpret a request in ordinary language, for example: `I need amoxicillin and paracetamol, I live in Bole`.

AI mode can respond briefly to greetings and basic questions about MedFinder, and can give a friendly acknowledgement when it interprets a medicine-search request. For a search, it extracts medicine names and may identify a sub-city; MedFinder then performs its normal search and shows the results. The prompt directs it to refuse dosage, diagnosis, treatment, and other medical-advice requests. Generated replies are not guaranteed to be error-free; do not rely on them for medical decisions. If the provider is unavailable, the application may fall back to ordinary search. If AI is not configured, choose normal search instead.

AI mode requires an API key and network access. Set `MEDFINDER_AI_KEY` in the local process environment; never put a real key into source control, a shared example settings file, screenshots, or public messages. The default provider/model settings are in `config/config.properties.example`.

## 5. Pharmacist workflows

Use **Login** with a pharmacist account. A new pharmacist can create an account from the start menu first.

### Register and manage a pharmacy

- Choose **Register a pharmacy** and provide its name, licence number, sub-city, and address/landmark.
- A newly submitted pharmacy is Pending until an administrator reviews it. Pending or rejected pharmacies are not included in customer search.
- **View pharmacy status and details** shows the current status and any rejection reason.
- **Edit pharmacy details** lets you keep existing values by pressing Enter at optional prompts. Changing a Verified pharmacy's licence or sub-city requires confirmation and can return it to Pending; an address-only change does not.
- **Resubmit a rejected pharmacy** sends it for review again after corrections.

### Manage stock

- **List stock** shows each medicine, quantity, price, last-confirmed time, and freshness.
- **Add stock** selects an active catalogue medicine and asks for quantity and price. Quantity may be zero; price must be greater than zero. Only one record per medicine is allowed for a pharmacy.
- **Edit stock** changes quantity/price and refreshes its confirmation time.
- **Remove stock** asks for confirmation before deleting the selected record.
- **Reconfirm selected stock or all stock** refreshes the last-confirmed time; reconfirming an existing record makes its freshness Fresh.
- **Browse active medicine catalogue** lets the pharmacist select a medicine for stock entry.

Choose **Logout** when finished.

## 6. Administrator workflows

Use **Login** with the administrator demonstration account.

- **Review pending pharmacies** displays pending applications. Approve a suitable pharmacy or reject it with a reason. Rejection without a reason is refused.
- **Withdraw a verified pharmacy** requires confirmation and a reason. A withdrawn pharmacy becomes Rejected and its stock is excluded from customer search.
- **List user accounts** displays user IDs, names, emails, and roles; it does not display password data.

Choose **Logout** when finished.

## 7. Demonstration accounts

These fictional classroom accounts are seeded by the project:

| Role | Email | Password |
|---|---|---|
| Administrator | `admin@medfinder.test` | `Admin@2026` |
| Pharmacist 1 | `pharmacist1@medfinder.test` | `Demo@2026` |
| Pharmacists 2–12 | `pharmacistN@medfinder.test` where N is 2–12 | `Demo@2026` |

Use these only with the project sample data. The CSV stores salted password hashes rather than these plain-text passwords.

## 8. Settings, data location, and reset

The example settings file documents the defaults, including:

- `data.directory=data`
- `time.zone=Africa/Addis_Ababa`
- `ai.model=gemini-flash-lite-latest`
- `ai.timeoutSeconds=15`

Environment variables override corresponding file settings; for example, `MEDFINDER_DATA_DIRECTORY` changes the working data directory. `MEDFINDER_AI_KEY` supplies the provider key.

To restore the default sample data, close the application and remove only the working `data/` directory. On the next launch, seed files are copied again. For a non-default `data.directory`, remove that configured working directory instead. **This deletes local registrations and pharmacy/stock changes.** Do not delete `src/main/resources/seed/`; those are the bundled sample files. Never run reset instructions against a directory containing user data you want to keep.

## 9. Common problems

| Problem | What to check |
|---|---|
| `java` or `mvn` is not recognized | Install Java 17+ or Maven 3.8+, then reopen the terminal and check `java -version` and `mvn -v`. |
| The jar cannot be found | Run `mvn clean package` successfully, then use the exact path `target/medfinder.jar` from the project root. |
| No sample data appears | Confirm the current working directory is the project root and that the configured working-data path is writable; close and restart after correcting it. |
| Login fails | Use the demonstration email/password exactly as listed above, or confirm the account exists in the selected working data directory. |
| AI says it is not configured | Set `MEDFINDER_AI_KEY` for the process and verify AI is enabled in the local settings. Keep the key private. |
| AI request fails or times out | Check network access, endpoint/model settings, and provider availability; use ordinary medicine search as a fallback. |
| A pharmacy or stock record is missing from search | Check pharmacy verification status, stock quantity, active medicine status, and selected sub-city. Pending/rejected pharmacies are not searchable. |

## 10. Scope and safety note

MedFinder is a classroom search application, not a pharmacy, prescriber, or medical decision system. It does not guarantee current availability and does not provide medical advice. Confirm stock and all medical questions with a qualified professional.
