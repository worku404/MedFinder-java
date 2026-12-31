# MedFinder Acceptance Test Worksheet

This worksheet turns the acceptance criteria in `01-software-requirements-specification.md` Section 4 into repeatable manual checks. The expected results below come from the SRS; **the actual-result fields are intentionally blank** until a tester runs each scenario. Passing unit tests do not count as execution of these end-to-end acceptance scenarios.

## Test record

- Build/commit tested: ______________________________
- Tester(s): ________________________________________
- Machine / OS: _____________________________________
- Java version: _____________________________________
- Date: _____________________________________________
- Data directory used: ______________________________

## Safe test setup

1. From the project root, run `mvn clean package` and confirm the build succeeds.
2. Use a separate, disposable data directory for acceptance testing (for example `target/acceptance-data`) by setting `MEDFINDER_DATA_DIRECTORY` before launching. Do not point the test at anyone's existing `data/` directory.
3. Start from an empty disposable directory so the application copies its bundled seed files there on first launch.
4. Use the fictional accounts documented in the README. Reset only the disposable directory between scenarios that need clean sample data.
5. Record defects with the test ID, exact steps, expected result, actual result, and build/commit. Do not mark a test passed without observing the expected behavior.

## Acceptance scenarios

| ID | Procedure | Expected result (SRS) | Actual result / status |
|---|---|---|---|
| AT-01 | Register a pharmacist. Log in as that pharmacist and register a pharmacy. Search as an anonymous customer. | The new pharmacy is Pending and is absent from customer search. | |
| AT-02 | Log in as administrator, select the pending pharmacy, choose Reject, and submit an empty reason. | The rejection is refused; the pharmacy is not rejected without a reason. | |
| AT-03 | Reject a pending pharmacy with a reason. Log in as its pharmacist and inspect status/reason, correct the details, then resubmit. | The pharmacist sees Rejected and the reason; resubmission changes the pharmacy to Pending. | |
| AT-04 | Approve a pending pharmacy as administrator. Log in as its pharmacist, add stock for an active medicine, then search as a customer. | The pharmacy is Verified and the stock appears in the next customer search. | |
| AT-05 | As a pharmacist, add one stock record for a medicine, then try adding that same medicine again to the same pharmacy. | The duplicate stock record is refused. | |
| AT-06 | As a pharmacist with multiple stock records, reconfirm several selected records (or all records). | The selected records' last-confirmed times become the current time and their freshness label is Fresh. | |
| AT-07 | Search for sample stock records seeded at 5, 30, and 60 hours old. | Results display Fresh, Aging, and Stale respectively. | |
| AT-08 | As an anonymous customer, search for a medicine with a typo, such as `amoxcillin`. | The intended medicine is found when it meets the configured similarity threshold. | |
| AT-09 | Set a sub-city, search for a medicine available in the selected area and elsewhere, then clear the sub-city and search again. | With a location selected, match levels appear and same-sub-city in-stock results are ordered first. After clearing it, the match labels are absent. | |
| AT-10 | Search for a medicine whose matching pharmacy has a stock record with quantity 0, alongside a matching record with positive quantity. | The zero-quantity result appears after in-stock results and is labelled `Out of stock (0)`. | |
| AT-11 | With AI configured and reachable, enter `I need amoxicillin and paracetamol, I live in Bole` in AI mode. | The interpreted medicine names and Bole are shown, then results are shown for each medicine with Bole pharmacies first. | |
| AT-12 | In AI mode, provide a request whose interpreted sub-city is an unknown spelling such as `Bolle Bulbula`. | A close match is selected when available; otherwise the customer is prompted to choose a listed sub-city or skip. | |
| AT-13 | In AI mode, ask for a dose or ask `what is paracetamol used for?`. | The fixed message explains that AI mode only finds medicines; no generated medical advice is displayed. | |
| AT-14 | With the AI provider configured, make the provider unreachable in a controlled test environment and submit a medicine-search request. | The customer is notified and the application performs normal search using the typed text. | |
| AT-15 | Start without an AI key (ensure no local key is exposed in logs or test artifacts) and open AI mode. Then use normal search. | AI mode reports it is not configured; non-AI features continue to work. | |
| AT-16 | From the start menu, enter the customer menu without registering or logging in. Exercise search, catalogue, AI mode, and location selection/clearing. | These public customer functions are available without login; no pharmacist or administrator action is exposed there. | |
| AT-17 | Make a supported data change (for example, update stock), close the application normally, restart it with the same disposable data directory, and inspect the change. | Data changes remain present after restart. | |
| AT-18 | In a controlled service-level test, call pharmacist/administrator operations with no authenticated session and with a session of the wrong role. | Both unauthorized operations are refused. | |
| AT-19 | Log in as administrator and list users. | Pharmacists and the administrator are listed with their roles; password/hash data is not shown. | |
| AT-20 | As administrator, attempt to withdraw a verified pharmacy with no reason, then provide a reason and retry. Search for its stock afterward. | Withdrawal without a reason is refused. With a reason, its status becomes Rejected and its stock no longer appears in search. | |
| AT-21 | As a pharmacist, try registering a pharmacy with an empty licence. Then try a licence that duplicates an existing one but differs only by letter case or spaces. | Both registrations are refused. | |
| AT-22 | As the owner of a Verified pharmacy, edit only its address, then separately edit its sub-city. Search after each change. | Address-only edit leaves the pharmacy Verified. A sub-city edit returns it to Pending and removes its stock from customer search. | |

## Execution log

| Test ID | Actual result / defect reference | Pass / Fail / Blocked | Tester | Date |
|---|---|---|---|---|
| AT-01 | | | | |
| AT-02 | | | | |
| AT-03 | | | | |
| AT-04 | | | | |
| AT-05 | | | | |
| AT-06 | | | | |
| AT-07 | | | | |
| AT-08 | | | | |
| AT-09 | | | | |
| AT-10 | | | | |
| AT-11 | | | | |
| AT-12 | | | | |
| AT-13 | | | | |
| AT-14 | | | | |
| AT-15 | | | | |
| AT-16 | | | | |
| AT-17 | | | | |
| AT-18 | | | | |
| AT-19 | | | | |
| AT-20 | | | | |
| AT-21 | | | | |
| AT-22 | | | | |

## Notes

- AI scenarios AT-11–AT-14 require a real configured provider for end-to-end confirmation. Do not record them as passed based only on stub-based unit tests.
- AT-14 should be tested using a controlled unavailable endpoint or network condition, not by disrupting a shared network.
- AT-18 is a service authorization check and may require a small test harness; the normal menus intentionally do not expose protected functions to anonymous customers.
- Acceptance results are a team/release activity. This file is a worksheet, not evidence that the scenarios have already passed.
