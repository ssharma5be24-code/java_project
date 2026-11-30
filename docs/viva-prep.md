# ParkSmart – Viva Preparation

Answers refer to real files. Practise saying each answer in 30–45 seconds.

---

## Member 1 — OOP, allocation algorithm, billing, exceptions

1. **Why is `Vehicle` abstract?** There is no "generic vehicle" in the car park; every vehicle is a bike, car or truck. `Vehicle` holds the shared state (registration, name, id) and declares `getType()` and `getCompatibleSlotTypes()` as abstract methods that each subclass must implement. You cannot write `new Vehicle(...)`.

2. **Where is polymorphism used?** `ParkingAllocationService.selectBestSlot` calls `vehicle.getCompatibleSlotTypes()` and `vehicle.canParkIn(...)` on a `Vehicle` reference; the JVM runs the `Bike`, `Car` or `Truck` version at runtime. Also `PaymentMethodFactory.forType(m).validateAndDescribe(...)` runs Cash/UPI/Card logic without `if/else`.

3. **Why aren't hourly rates stored in the subclasses?** Rates are business data that change; they live in `parking_rates` so the manager can change them without recompiling. The rate used is copied onto the ticket at checkout so old bills never change.

4. **Explain the allocation algorithm.** Filter the candidate slots to AVAILABLE and compatible, then take the minimum by a comparator: (1) rank of the slot size in the vehicle's preference list, (2) floor number, (3) slot number. Bike prefers SMALL→MEDIUM→LARGE, car MEDIUM→LARGE, truck LARGE.

5. **Complexity?** `stream().filter().min(comparator)` visits each slot once: O(n) time, O(1) extra memory. Sorting would be O(n log n) and unnecessary because we need only the best one. `indexOf` on a list of at most 3 sizes is constant time.

6. **Why "best fit" instead of "first free slot"?** If a bike took a large slot, a truck arriving later could be refused although the facility has space. Smallest-fitting-first keeps large slots for large vehicles; lowest floor first minimises walking/driving.

7. **What if two operators allocate the same slot at the same moment?** The service chooses a slot in Java, but claims it with `UPDATE parking_slots SET status='OCCUPIED' WHERE slot_id=? AND status='AVAILABLE'`. MySQL executes that atomically; only one transaction gets "1 row updated". The loser retries with the next best slot (up to 3 times). Tested with 10 threads and one free slot: exactly one success.

8. **State the billing rule.** `billedHours = max(1, ceil(seconds / 3600))`, `amount = rate × billedHours`, 2 decimals, HALF_UP. 60 min → 1 h, 61 min → 2 h, 0 min → 1 h. Car 2 h 15 min → 3 × ₹40 = ₹120.00.

9. **Why `BigDecimal` and not `double`?** `double` cannot represent 0.1 exactly, so money sums drift (0.1+0.2 = 0.30000000000000004). `BigDecimal` is exact decimal arithmetic with explicit rounding; the database uses `DECIMAL` for the same reason.

10. **How do you compute ceil without floating point?** `(seconds + 3599) / 3600` with long integer division (`BillingService`).

11. **Why is `ParkingException` checked but `DatabaseOperationException` unchecked?** Business errors (vehicle already parked, facility full) are expected and must be shown to the user, so the compiler forces controllers to catch them. A database failure is not something the caller can fix; it travels up as an unchecked exception, is logged with the stack trace in `BaseServlet`, and the user gets a generic message.

12. **Name the custom exceptions.** `ParkingFullException`, `NoCompatibleSlotException`, `DuplicateVehicleException`, `InvalidVehicleException`, `InvalidTicketException`, `SlotUnavailableException`, `PaymentException` — all extend `ParkingException`.

13. **Difference between ParkingFull and NoCompatibleSlot?** Full = zero AVAILABLE slots of any size. NoCompatible = free slots exist but none fits (e.g. only small slots free for a truck). The service checks `countAvailable()` to decide.

14. **What is the Factory pattern here?** `VehicleFactory.create(type, …)` returns the right subclass via an exhaustive `switch` expression; `PaymentMethodFactory.forType` returns the strategy from an `EnumMap`. Callers never use `new Car(...)` directly.

15. **How is the clock handled and why?** `ParkingService` receives a `java.time.Clock` in its constructor: `Clock.system(Asia/Kolkata)` in production, a controllable test clock in integration tests, so "2 h 15 min later" can be tested without waiting.

---

## Member 2 — JSP/JSTL, MVC, Bootstrap, charts, PRG, XSS

1. **Explain MVC in ParkSmart.** Model = domain classes + services + repositories (`model`, `service`, `repository`). View = JSPs in `WEB-INF/views` that only display request attributes. Controller = `@WebServlet` classes in `controller` that read parameters, call one service method, set attributes and forward or redirect.

2. **Why are JSPs inside `WEB-INF`?** The container never serves files under `WEB-INF` directly, so a user cannot open `dashboard.jsp` without the servlet preparing its data (tested: direct URL → 404).

3. **How did you avoid scriptlets?** `web.xml` sets `<scripting-invalid>true</scripting-invalid>` for `*.jsp` and `*.jspf`; any `<% %>` causes a translation error. Views use EL `${…}` and JSTL `c:if`, `c:forEach`, `c:choose`, `c:out`, `fmt:formatNumber`, `fn:escapeXml`.

4. **What is PRG and where is it used?** Post/Redirect/Get: after a successful POST the servlet sends a 302 redirect to a GET page. `/entry` POST → `/ticket?id=…`, `/checkout` POST → `/receipt?id=…`, `/slots/maintenance` → `/layout`. Refreshing the result page repeats only the GET, so a vehicle is not parked twice and nothing is paid twice.

5. **How do messages survive the redirect?** Flash messages: `BaseServlet.flash()` stores a `FlashMessage` in the session; `alerts.jspf` shows it and removes it with `<c:remove>`, so it appears exactly once.

6. **What happens on a validation error?** No redirect: the servlet sets `error` plus the user's previous values and forwards back to the form with HTTP 400, so the user sees the message and does not retype.

7. **How do you prevent XSS?** Every user-supplied value is printed with `<c:out>` (or `fn:escapeXml` inside attributes), which escapes `< > & " '`. Chart data is produced by `util/Json`, which escapes `<`, `>`, `&`, quotes as `<` etc. so it cannot close the `<script>` block. Tested with the name `<script>alert(1)</script>`.

8. **How does chart data get from Java to Chart.js without a JSON library?** The servlet builds `Map`/`List` objects, `Json.write()` serialises them, the JSP prints them into `<script type="application/json" id="chart-data">`, and `app.js` does `JSON.parse(...)` and creates the charts.

9. **Which charts are shown?** Dashboard: occupancy doughnut, floor-wise stacked bar (occupied/available/maintenance), parked-by-type pie. Reports: 7-day revenue line, served-by-type pie, floor occupancy horizontal bar.

10. **Why bundle Bootstrap and Chart.js instead of a CDN?** The demo must work offline; files are under `assets/vendor` with their licences.

11. **How is the layout responsive?** Bootstrap grid; the sidebar uses `offcanvas-lg` (fixed on ≥ 992 px, slide-in menu on phones); slot grid goes from 5 to 4 to 3 columns via CSS media queries. Verified at 412 px width: no horizontal scroll.

12. **How does the shared layout work?** Each page statically includes `common/header.jspf` (head, sidebar, top bar, alerts) and `common/footer.jspf` (scripts). The active menu item comes from the `activeNav` attribute set by `BaseServlet.render()`. `taglibs.jspf` is auto-included by `web.xml` (`include-prelude`).

13. **What does `EncodingFilter` do?** Sets UTF-8 on every request and response before parameters are read, so names and the ₹ sign are handled correctly.

14. **How is printing handled?** `@media print` in `app.css` hides the sidebar, top bar, buttons and alerts so only the ticket/receipt card prints.

15. **How are errors shown to users?** Business errors: Bootstrap alerts with the exception message. 404/405/500 and uncaught exceptions: `web.xml` error pages → `error.jsp`. Database down: `BaseServlet` catches `DatabaseOperationException` and shows "Database unavailable" with status 503. Never a stack trace.

---

## Member 3 — Schema, constraints, JDBC, transactions, concurrency, pooling

1. **List the tables.** `parking_floors`, `parking_slots`, `vehicles`, `parking_rates`, `parking_tickets`, `payments`. Floors 1–N slots; vehicle 1–N tickets; slot 1–N tickets over time; ticket 1–0..1 payment.

2. **How do you enforce "one active ticket per vehicle" in MySQL, which has no partial unique index?** Stored generated column `active_vehicle_key = IF(ticket_status='ACTIVE', vehicle_id, NULL)` with a UNIQUE key. Completed tickets have NULL, and UNIQUE allows many NULLs, so history is unlimited but only one ACTIVE row per vehicle can exist. Same for `active_slot_key` per slot.

3. **How do you prevent duplicate payment?** `payments.ticket_id` is UNIQUE; the service also locks the ticket with `SELECT … FOR UPDATE` and refuses non-ACTIVE tickets.

4. **Other constraints?** Foreign keys (slot→floor, ticket→vehicle/slot, payment→ticket); CHECK constraints on every enum-like column, `hourly_rate > 0`, `amount >= 0`, `exit_time >= entry_time`; UNIQUE on registration, slot code, (floor, slot number), floor number, rate per vehicle type.

5. **Why `VARCHAR` + `CHECK` instead of MySQL `ENUM`?** Values equal the Java enum names, so `Enum.valueOf` maps 1:1; adding a value is a simple constraint change; CHECK is standard SQL and enforced since MySQL 8.0.16.

6. **Why does `parking_slots` have a `status` column if occupancy can be derived from tickets?** Deliberate denormalisation: it stores MAINTENANCE (which no ticket represents) and enables the atomic conditional UPDATE for claiming a slot. Consistency is kept because it is always changed in the same transaction as the ticket.

7. **Why PreparedStatement?** Parameters are sent separately from the SQL text, so input can never change the query (SQL injection), and the statement can be cached. Even the dynamic records search adds `?` placeholders with values in a `List<Object>`.

8. **What is a transaction here?** `TransactionManager.inTransaction` disables auto-commit, runs the lambda, commits, or rolls back on any exception and returns the connection. Entry = vehicle insert + slot claim + ticket insert; checkout = payment insert + ticket update + slot release. Tested: a forced failure after the slot claim leaves the slot AVAILABLE and no vehicle row.

9. **Which isolation level and why?** READ COMMITTED (set in `DatabaseConfig`). Every statement sees the latest committed data, so a retry after losing a slot sees the new state; InnoDB takes no gap locks, avoiding deadlocks when several new vehicles are inserted concurrently. Correctness relies on the conditional UPDATE, row locks and unique keys, not on REPEATABLE READ.

10. **Explain `SELECT … FOR UPDATE`.** It reads a row and locks it until the transaction ends; a second transaction trying to lock the same row waits. Used for the vehicle during entry and the ticket during checkout, so two simultaneous checkouts of the same ticket are serialised and the second sees COMPLETED.

11. **What does HikariCP do?** Keeps a pool of open MySQL connections (max 10). `getConnection()` borrows one in microseconds instead of opening a TCP connection + authenticating each time; `close()` returns it. Configured with a 5-second connection timeout and `initializationFailTimeout=-1` so the app starts even if MySQL is down.

12. **How are resources closed?** try-with-resources on every `PreparedStatement` and `ResultSet`; `TransactionManager` closes the connection in `finally`; `AppBootstrap.contextDestroyed` closes the pool on undeploy.

13. **How are dates/times stored?** `DATETIME` in IST; JDBC URL has `serverTimezone=Asia/Kolkata`; the pool runs `SET time_zone='+05:30'`; Java uses `LocalDateTime` via `setObject`/`getObject(…, LocalDateTime.class)`. "Today" for reports is computed from the Java clock and passed as parameters.

14. **How does pagination work?** One `COUNT(*)` query with the same WHERE clause for the total, then `ORDER BY entry_time DESC LIMIT ? OFFSET ?` (25 per page). The page number is clamped to the last page.

15. **How are the DB integration tests isolated?** They run against `parksmart_test`, recreate the tables from the real `schema.sql` + `seed.sql` before each test, and are skipped if MySQL is unreachable. They refuse to run against the default `parksmart` URL.

---

## 10 questions every member must answer

1. **Walk through the full request flow of a vehicle entry.** Browser POSTs `/entry` → `EncodingFilter` sets UTF-8 → `EntryServlet.doPost` reads `registrationNumber`, `vehicleType`, `customerName` → `ParkingService.parkVehicle` validates, then `TransactionManager` borrows a pooled connection and starts a transaction → `VehicleRepository` finds/locks or inserts the vehicle → active-ticket check → `ParkingSlotRepository.findAvailableByTypes` → `ParkingAllocationService.selectBestSlot` → `claimSlot` conditional UPDATE → `ParkingTicketRepository.insert` → commit → servlet stores a flash message and redirects (302) to `/ticket?id=…` → browser GETs `/ticket` → `TicketServlet` loads the ticket and forwards to `ticket.jsp` → HTML returned.

2. **Full flow of checkout?** POST `/checkout` (ticketId, paymentMethod, reference/tendered) → `CheckoutServlet` → `ParkingService.checkout`: lock ticket, verify ACTIVE, recompute bill with `BillingService` using DB rate and current time, validate with the `PaymentMethod` strategy, insert payment, complete ticket, release slot, commit → redirect to `/receipt?id=…`.

3. **Why Tomcat 10.1 and `jakarta.*`?** Java EE moved to the Eclipse Foundation as Jakarta EE and renamed packages from `javax.*` to `jakarta.*` (Jakarta EE 9+). Tomcat 10.1 implements Servlet 6.0 / JSP 3.1 with `jakarta.*`. Mixing the two fails at runtime.

4. **What is `AppBootstrap`?** A `@WebListener` that runs once at startup: creates the HikariCP pool, `TransactionManager`, repositories and services (manual dependency injection) and stores the services in the `ServletContext`; closes the pool at shutdown.

5. **Are servlets thread-safe here?** Tomcat uses one servlet instance for many concurrent requests. Our servlets have no mutable fields; services and repositories are stateless; per-request data lives in local variables and request attributes; DB consistency is guaranteed by transactions and constraints.

6. **What happens if MySQL is stopped during the demo?** Borrowing a connection times out after 5 s, `TransactionManager` wraps the `SQLException` in `DatabaseOperationException`, `BaseServlet` logs it and returns a 503 "Database unavailable" page. When MySQL restarts, the pool reconnects automatically.

7. **What collections did you use and why?** `ArrayList` (ordered results, O(1) append), `EnumMap` (rates, payment strategies, status counts: array-backed, O(1), enum order), `LinkedHashMap` (floors in layout, zero-filled daily revenue, query string: insertion order + O(1) lookup), `HashSet` (slots lost in a race: O(1) `contains`), `List<Object>` for SQL parameters, `Optional` for "maybe not found". No `Queue`, because there is no waiting line: entry is refused when full.

8. **What would you add next?** Login with roles (operator/manager) and CSRF tokens, a rates/slots admin page, reservations, a real payment gateway, number-plate recognition at the gate.

9. **How did you test the project?** 58 unit tests (algorithm, billing, validation, payments), 20 MySQL integration tests (flows, constraints, concurrency, rollback), a 55-check HTTP script against the deployed WAR, and manual checks (DB down, Tomcat restart, mobile). Results in `docs/test-cases.md`.

10. **What are the limitations?** No authentication, no queue/reservations, no tariff UI, simulated payments, single facility/time zone, demo history is generated sample data.
