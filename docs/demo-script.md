# MedFinder Demonstration Script (Draft)

Use this script with the reviewed release candidate and the presentation outline. It is a rehearsal aid; it does not mean the demonstration has been performed or accepted.

## Before presenting

- [ ] Clone/checkout the exact release candidate and record its commit.
- [ ] On that machine, run `mvn clean package` and `java -jar target/medfinder.jar`.
- [ ] Verify Java 17+, settings, terminal input, and the correct working directory.
- [ ] Use a disposable demonstration data directory. Reset only that directory; do not remove a real user's data.
- [ ] Verify the seed data and demonstration accounts on that machine.
- [ ] Decide whether live AI is safe to show. Confirm key and connectivity privately; never display or log the key.
- [ ] Prepare a no-AI fallback. Do not claim live AI passed if it was not tested with the provider.
- [ ] Close unrelated applications and hide secrets/notifications from screen sharing.

## Opening (about 1 minute)

**Say:** “MedFinder is a Java command-line prototype for helping a patient find a medicine at a verified pharmacy before travelling. It shows reported quantity, price, location, and how recently the stock was confirmed.”

**Show:** Slide 1. State that the sample data is for demonstration and availability should be confirmed with the pharmacy.

## Architecture (about 1 minute)

**Say:** “The console menus call application services. Services use repository interfaces, whose current file-backed implementations persist CSV data. This keeps the business operations separate from the CSV details. `Main` starts the application and `AppContext` wires its objects together.”

**Show:** Architecture slide/diagram. Point out the repository boundary and the AI adapter only if those exact components are in the release candidate.

## Pharmacy registration and approval (about 2 minutes)

1. From the start menu choose **Login** or pharmacist registration as appropriate.
2. Log in with a demonstration pharmacist account, or create a test pharmacist account in the disposable data set.
3. Choose **Register a pharmacy** and enter a clearly fictional demo name/licence, choose a sub-city, and provide an address.
4. Show **View pharmacy status and details** and point out Pending status.
5. Log out. Log in as administrator and choose **Review pending pharmacies**; approve the demo pharmacy.
6. Log out, return as the pharmacist, choose **Add stock**, select an active medicine, and enter a demo quantity and price.

**Say:** “A pharmacy must be verified before its stock is visible in customer search.”

**Fallback:** If login or registration fails, do not spend the presentation debugging. Use a seeded verified pharmacy and describe the flow; record the issue for follow-up.

## Anonymous customer search (about 2 minutes)

1. Return to the start menu and choose **Find medicines**; no login is required.
2. Search for a sample medicine with a typo (for example, `amoxcillin`).
3. Point out the pharmacy, sub-city, address, price, quantity, and freshness columns.
4. Choose **Set sub-city**, select Bole, and repeat the search.
5. Explain the same-sub-city label/order; clear the location when finished.
6. If the current data includes a zero-quantity result for this medicine, point out `Out of stock (0)` and clarify that it is not available stock.

**Say:** “Freshness reflects the age of the last confirmation, not a guarantee that stock is still available.”

## AI mode (up to 1 minute; optional)

Only do the live-provider version if it was verified on this exact machine immediately before the presentation.

- Enter: `I need amoxicillin and paracetamol, I live in Bole`.
- Show extracted keywords/location and the resulting normal MedFinder searches.
- Ask a medical-advice question and show the fixed out-of-scope response.

**If live AI is not verified:** state that AI mode requires a private key and network access, then demonstrate ordinary search or show the not-configured/fallback behavior. Never present canned output as a live API result.

## Closing (about 30 seconds)

**Say:** “The main design choice is that search and freshness rules live in services/logic, while CSV storage is behind repository contracts. The prototype is not medical advice, and customers should confirm stock with a pharmacy. We have [state only the acceptance scenarios actually executed] verified; remaining checks are [name them].”

## After the demonstration

- [ ] Record the exact commit, machine, and settings used.
- [ ] Fill actual results in `docs/test-cases.md`; leave unrun cases marked Not Run/Blocked.
- [ ] Capture defects with steps, expected/actual behavior, and owner.
- [ ] Remove only disposable demo data if required; preserve user data and private configuration.
