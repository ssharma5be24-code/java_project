# ParkSmart – Test Cases and Results

All results below come from runs on 30 November 2026 (Ubuntu 24.04, OpenJDK 21.0.13, Maven 3.9.11, MySQL 8.0.46, Tomcat 10.1.62).

| Suite | Command | Result |
|---|---|---|
| Unit tests | `mvn test` | **58 run, 0 failures, 0 errors** |
| Unit + MySQL integration | `mvn verify -Pdb-tests` | **78 run, 0 failures, 0 errors** (integration suite repeated 5 more times: all green) |
| HTTP end-to-end | `bash scripts/http-smoke-test.sh` (after `reset-demo.sql`) | **55 passed, 0 failed** |
| Operational / manual | see section 4 | 6 / 6 passed |

Parameterised tests count each value as a separate JUnit test, which is why 41 rows below represent 58 JUnit tests.

## 1. Unit tests (no database)

| Test ID | Description | Input | Expected | Actual | Pass/Fail |
|---|---|---|---|---|---|
| UT-01 | Bike gets a SMALL slot first | Bike; free LARGE F1-S17, MEDIUM F1-S09, SMALL F2-S01 | F2-S01 (size beats floor) | as expected | Pass |
| UT-02 | Bike falls back to MEDIUM, then LARGE | Bike; only MEDIUM+LARGE free / only LARGE free | F1-S09 / F1-S17 | as expected | Pass |
| UT-03 | Car gets a MEDIUM slot | Car; SMALL, LARGE, MEDIUM F3-S10 free | F3-S10 | as expected | Pass |
| UT-04 | Car falls back to LARGE, never SMALL | Car; SMALL+LARGE free / only SMALL | F2-S18 / none | as expected | Pass |
| UT-05 | Truck gets LARGE only | Truck; S, M, L free | F3-S20 (LARGE) | as expected | Pass |
| UT-06 | Truck gets nothing when only S/M are free | Truck; SMALL+MEDIUM free | Optional.empty() | as expected | Pass |
| UT-07 | Occupied & maintenance slots never chosen | list with OCCUPIED/MAINTENANCE slots | only AVAILABLE slot returned | as expected | Pass |
| UT-08 | Tie-break: lowest floor, then lowest slot | Car; F3-S09, F2-S12, F2-S10, F2-S11 | F2-S10 | as expected | Pass |
| UT-09 | Empty/null input | empty list, null list, null vehicle | Optional.empty() | as expected | Pass |
| UT-10 | Exactly 60 min = 1 h | car, 60 min | 1 h, ₹40.00 | as expected | Pass |
| UT-11 | 0 min charged minimum 1 h | car, 0 min | 1 h, ₹40.00 | as expected | Pass |
| UT-12 | 61 min = 2 h | car, 61 min | 2 h | as expected | Pass |
| UT-13 | 3601 s starts a new hour | car, 1 h 0 min 1 s | 2 h | as expected | Pass |
| UT-14 | 2 h 15 min car | car, 135 min, ₹40/h | 3 h, ₹120.00, "2 h 15 min" | as expected | Pass |
| UT-15 | Per-type rates | 90 min; ₹20/₹40/₹70 | ₹40 / ₹80 / ₹140 | as expected | Pass |
| UT-16 | Rounding HALF_UP to 2 decimals | rate 12.345, 30 min | ₹12.35 | as expected | Pass |
| UT-17 | Exit before entry rejected | exit = entry − 1 min | IllegalArgumentException | as expected | Pass |
| UT-18 | Null arguments rejected | null entry/exit/rate | IllegalArgumentException | as expected | Pass |
| UT-19 | Non-positive rate rejected | rate 0 | IllegalArgumentException | as expected | Pass |
| UT-20 | Registration normalisation | "  pb 10-ab 1234 " | PB10AB1234 | as expected | Pass |
| UT-21 | Valid registrations accepted (8 cases) | PB10AB1234, DL3C1234, CH01A0001, HR26DK8337, MH12ABC1234, KA011234, 22BH1234AA, 21BH0001A | valid | as expected | Pass |
| UT-22 | Invalid registrations rejected (10 cases) | "", PB, 1234, PB10AB123, PB10ABCD1234, P10AB1234, PB10AB12345, 22BH1234, 22BH1234ABC, PB-10-AB-12#4 | invalid | as expected | Pass |
| UT-23 | validate() returns normalised value / rejects empty | "pb-10-ab-1234", "  ", null, ABC | PB10AB1234 / InvalidVehicleException | as expected | Pass |
| UT-24 | Ticket code format | 42, 1234567 | PS-000042, PS-1234567 | as expected | Pass |
| UT-25 | Ticket code parse (several spellings) | PS-000042, ps-000042, PS-42, 42 | 42 | as expected | Pass |
| UT-26 | Ticket code garbage rejected | "", null, PS-ABC, PS-0, -5 | InvalidTicketException | as expected | Pass |
| UT-27 | Ticket code round trip | 1, 9, 99999, 1000000 | same id | as expected | Pass |
| UT-28 | Ticket code vs registration detection | PS-000042, 42, PB10AB1234, PS000042 | true, true, false, false | as expected | Pass |
| UT-29 | Payment factory returns matching strategy | CASH, UPI, CARD | CashPayment, UpiPayment, CardPayment | as expected | Pass |
| UT-30 | Cash computes change | due ₹120; tendered 200 / 120.00 | "Tendered ₹200.00, change ₹80.00" / change ₹0.00 | as expected | Pass |
| UT-31 | Cash insufficient/invalid | 100, "", abc | PaymentException | as expected | Pass |
| UT-32 | UPI reference validation | 412345678901, axis1234abcd, 1234567, 1234-5678-90, "", 36×A | 2 valid, 4 PaymentException | as expected | Pass |
| UT-33 | Card accepts only last 4 digits | 4242, 424, 16 digits, 42a2, null | "Card ending 4242", 4 PaymentException | as expected | Pass |
| UT-34 | Factory creates correct subclass | BIKE, CAR, TRUCK | Bike, Car, Truck | as expected | Pass |
| UT-35 | Polymorphic compatible slot lists | Vehicle[] of 3 types | [S,M,L], [M,L], [L] | as expected | Pass |
| UT-36 | Compatible list immutable | add() on list | UnsupportedOperationException | as expected | Pass |
| UT-37 | VehicleType.fromString | " car ", BUS, "", null | CAR / InvalidVehicleException | as expected | Pass |
| UT-38 | Floor counts and occupancy (composition) | 4 slots: 1 occ, 2 free, 1 maint | 1 / 2 / 1, 25.0 %; foreign slot rejected | as expected | Pass |
| UT-39 | INR formatting with Indian grouping | 1234, 123456.5, 0, 123456789, 99999.99, 100, null | ₹1,234.00, ₹1,23,456.50, ₹0.00, ₹12,34,56,789.00, ₹99,999.99, ₹100.00, — | as expected | Pass |
| UT-40 | Duration text | 45, 135, 1445 min | 45 min, 2 h 15 min, 1 d 0 h 5 min | as expected | Pass |
| UT-41 | Date-time text | 2026-11-30 14:05 | 30 Nov 2026, 02:05 PM | as expected | Pass |

Source: `ParkingAllocationServiceTest` (UT-01–09), `BillingServiceTest` (UT-10–19), `RegistrationValidatorTest` (UT-20–23), `TicketCodesTest` (UT-24–28), `PaymentMethodTest` (UT-29–33), `VehicleFactoryTest` (UT-34–38), `FormatsTest` (UT-39–41).

## 2. Integration tests (MySQL `parksmart_test`, `@Tag("db")`)

Each test starts from a freshly created schema + seed (60 free slots) and a fixed test clock (30 Nov 2026 10:00 IST).

| Test ID | Description | Input | Expected | Actual | Pass/Fail |
|---|---|---|---|---|---|
| IT-01 | Full entry → checkout flow | park PB10AB1234 CAR; +2 h 15 min; quote; pay cash ₹200 | F1-S09 allocated; bill 3 h ₹120.00; payment row ₹120.00 with change ₹80; ticket COMPLETED; slot AVAILABLE; today revenue ₹120.00 | as expected | Pass |
| IT-02 | Best-fit allocation per type on empty facility | bike, car, truck, bike | F1-S01, F1-S09, F1-S17, F1-S02 | as expected | Pass |
| IT-03 | Duplicate active vehicle rejected | same car parked twice | DuplicateVehicleException; 1 ticket; 1 occupied slot | as expected | Pass |
| IT-04 | Registration known as another type | CAR checked out, then same reg as TRUCK | InvalidVehicleException "already registered as a CAR" | as expected | Pass |
| IT-05 | Returning vehicle parks again | park, checkout, park with new name | new ticket; still 1 vehicle row; name updated | as expected | Pass |
| IT-06 | Duplicate checkout rejected | checkout same ticket twice | InvalidTicketException "already checked out"; 1 payment | as expected | Pass |
| IT-07 | Invalid payment rolls back | cash ₹10 for ₹40 bill | PaymentException; ticket ACTIVE; 0 payments; slot OCCUPIED | as expected | Pass |
| IT-08 | Second payment violates UNIQUE (SQL level) | raw INSERT into payments for paid ticket | SQLIntegrityConstraintViolationException | as expected | Pass |
| IT-09 | One ACTIVE ticket per vehicle / per slot (SQL level) | raw INSERTs of 2nd ACTIVE ticket; 2 COMPLETED rows | both ACTIVE inserts rejected; COMPLETED history allowed | as expected | Pass |
| IT-10 | FK & CHECK constraints | ticket for vehicle 999999; type BUS; rate −5 | all rejected by MySQL | as expected | Pass |
| IT-11 | Facility full | all slots OCCUPIED; park bike | ParkingFullException; no ticket; vehicle insert rolled back | as expected | Pass |
| IT-12 | No compatible slot | all LARGE in maintenance; park truck; park bike | NoCompatibleSlotException mentioning LARGE; bike still parks in SMALL | as expected | Pass |
| IT-13 | Concurrency: 10 threads, 1 slot | only F2-S12 available; 10 different cars at once | exactly 1 success (F2-S12), 9 rejected, 1 ACTIVE ticket, no double allocation | as expected | Pass |
| IT-14 | Rollback after slot claim | ticket insert forced to throw SQLException | DatabaseOperationException; slot still AVAILABLE; no vehicle row; 60 free slots | as expected | Pass |
| IT-15 | TransactionManager rollback | claim slot then throw inside inTransaction | slot F1-S01 still AVAILABLE | as expected | Pass |
| IT-16 | Exit lookup errors | PS-999, PB99ZZ9999, hello, blank, completed ticket, reg of completed | "No ticket PS-000999", not found, invalid, "already checked out", "not parked now" | as expected | Pass |
| IT-17 | Maintenance toggle | enable F1-S01; park bike; enable again; disable; enable occupied | F1-S01 MAINTENANCE and skipped (bike → F1-S02); 2nd enable & occupied refused | as expected | Pass |
| IT-18 | Records search filters | 3 tickets, 1 completed | by reg CH01 → 1 (UPI); by ticket id; by TRUCK → 1; ACTIVE 2 / COMPLETED 1; date today 3 / yesterday 0 | as expected | Pass |
| IT-19 | Pagination | 7 tickets, page size 3 | 3 pages; page 3 has 1 row; page 99 clamped to 3 | as expected | Pass |
| IT-20 | Report aggregates | truck 61 min paid ₹140; bike parked | total revenue ₹140.00; 1 occupied; 7 days zero-filled, today ₹140; busiest Ground Floor; avg stay 61 min | as expected | Pass |

Source: `src/test/java/com/parksmart/integration/ParkingServiceDbTest.java`.

## 3. End-to-end HTTP tests (deployed WAR on Tomcat 10.1)

Real HTTP requests with `curl` (cookies kept, redirects not followed so PRG can be verified). Inputs and expected values are in the script; key cases: bike `pb 11-bk 1001` → SMALL slot, car `CH01CR2002` → MEDIUM, truck `HR55TR3003` → LARGE, duplicate, `ABC123`, empty registration, type `BUS`, XSS name `<script>alert(1)</script>`, cash ₹10 (insufficient) then ₹100 with a forged `amount=0.01` field (ignored), re-POST of checkout, UPI `12-34` then `412345678901`, full card number then `4242`, maintenance on free/occupied slots, records filters, 404s.

| Test ID | Description | Input | Expected | Actual | Pass/Fail |
|---|---|---|---|---|---|
| HT-01 (H-PAGE) | GET /dashboard returns 200 | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-02 (H-PAGE) | GET /layout returns 200 | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-03 (H-PAGE) | GET /entry returns 200 | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-04 (H-PAGE) | GET /exit returns 200 | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-05 (H-PAGE) | GET /records returns 200 | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-06 (H-PAGE) | GET /reports returns 200 | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-07 (H-ROOT) | GET / redirects (302) | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-08 (H-E01) | bike entry redirects to ticket (PRG 302) | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-09 (H-E04) | flash message shown once on the page after the redirect | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-10 (H-E02) | bike allocated SMALL slot (best fit) | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-11 (H-E03) | registration normalised to PB11BK1001 | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-12 (H-E05) | flash message gone on next page | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-13 (H-E06) | car allocated MEDIUM slot | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-14 (H-E07) | truck allocated LARGE slot | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-15 (H-E08) | duplicate active vehicle rejected (400, message) | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-16 (H-E09) | form re-rendered with previous value | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-17 (H-E10) | invalid registration rejected | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-18 (H-E11) | empty registration rejected | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-19 (H-E12) | invalid vehicle type rejected | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-20 (H-E13) | missing vehicle type rejected | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-21 (H-E14) | registration known as another type rejected | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-22 (H-E15) | customer name HTML-escaped (XSS) | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-23 (H-D01) | dashboard occupied count increased by 4 (10 -> 14) | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-24 (H-X01) | exit lookup by ticket code shows bill (₹20.00 minimum 1 h) | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-25 (H-X02) | exit lookup by registration (normalised) | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-26 (H-X03) | unknown ticket code -> friendly message | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-27 (H-X04) | registration without active ticket -> message | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-28 (H-P01) | cash less than due rejected | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-29 (H-P02) | cash payment succeeds -> receipt (PRG) | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-30 (H-P03) | receipt shows server-computed amount & change (form amount ignored) | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-31 (H-P04) | duplicate checkout (re-POST) rejected | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-32 (H-P05) | invalid UPI reference rejected | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-33 (H-P06) | UPI payment succeeds | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-34 (H-P07) | full card number rejected | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-35 (H-P08) | card payment succeeds | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-36 (H-P09) | card receipt stores only last four | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-37 (H-P10) | unknown payment method rejected | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-38 (H-P11) | invalid ticket id on checkout -> 400 | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-39 (H-D02) | vehicles served increased by 3 (124 -> 127) | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-40 (H-D03) | occupied back to before + 1 | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-41 (H-L01) | slot put under maintenance (flash) | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-42 (H-L02) | slot returned to service | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-43 (H-L03) | maintenance on occupied slot refused | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-44 (H-R01) | records filter by registration | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-45 (H-R02) | records filter by ticket code | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-46 (H-R03) | records filter by type + status | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-47 (H-R04) | active tab shows live duration | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-48 (H-R05) | date filter with no match -> empty state | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-49 (H-R06) | bad filter values -> warnings, page still 200 | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-50 (H-R07) | pagination page 2 | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-51 (H-ER1) | unknown ticket -> 404 friendly page | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-52 (H-ER2) | unknown URL -> 404 friendly page | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-53 (H-ER3) | JSPs not directly accessible | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-54 (H-ER4) | UTF-8 rupee sign rendered | see `scripts/http-smoke-test.sh` | as described | as described | Pass |
| HT-55 (H-ER5) | no stack traces in any page | see `scripts/http-smoke-test.sh` | as described | as described | Pass |

## 4. Operational and manual tests

| Test ID | Description | Input | Expected | Actual | Pass/Fail |
|---|---|---|---|---|---|
| OP-01 | Database down → friendly error page | stop MySQL (`service mysql stop`), open /dashboard and POST /entry | HTTP 503 page "Database unavailable … check that MySQL is running" after ~5 s pool timeout; no SQL/stack trace on page; full trace in catalina.out | 503 + friendly page for both requests; 0 occurrences of 'Exception' in HTML | Pass |
| OP-02 | Recovery after MySQL restarts | `service mysql start`, reload /dashboard | 200, normal dashboard | 200 | Pass |
| OP-03 | Data persists after Tomcat restart | note record count, `catalina.sh stop`, `start`, reload /records | same count; previously created PB11BK1001 still listed | 138 before, 138 after; PB11BK1001 found; log shows "ParkSmart connection pool closed" on shutdown | Pass |
| OP-04 | FK violation attempt | INSERT parking_tickets with vehicle_id 999999 | rejected by FK constraint | SQLIntegrityConstraintViolationException (IT-10) | Pass |
| OP-05 | Responsive layout | Pixel 7 emulation (412 px) | no horizontal scroll; sidebar becomes off-canvas menu | scrollWidth 412 = innerWidth 412; menu opens | Pass |
| OP-06 | Browser console clean | load all 6 main pages in Chromium | no JavaScript errors | 0 console errors | Pass |

## 5. Not tested

- Browsers other than Chromium (Firefox/Safari/Edge) were not tested; the UI uses standard Bootstrap 5.3 only.
- Printing was checked only through the `@media print` rules, not on a physical printer.
- Load/performance testing beyond the 10-thread concurrency test was not performed.
