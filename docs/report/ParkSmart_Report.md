---
lang: en-IN
---

<div class="cover">

# ParkSmart — Smart Multi-Level Parking Management System {.unnumbered}

**Project Report**

Submitted in partial fulfilment of the requirements of the course\
**UCS553 Enterprise Web Application**

**Submitted by**

| Name | Roll Number |
|---|---|
| [STUDENT NAME 1] | [ROLL NO 1] |
| [STUDENT NAME 2] | [ROLL NO 2] |
| [STUDENT NAME 3] | [ROLL NO 3] |

**Under the guidance of**\
[FACULTY GUIDE]

Department of Computer Science and Engineering\
Thapar Institute of Engineering and Technology, Patiala

November 2026

</div>

<div style="page-break-after: always;"></div>

# Abstract {.unnumbered}

Manual parking management in multi-level facilities leads to long entry queues, poor use of
space, billing disputes and no reliable record of who parked where. This report presents
**ParkSmart**, a web-based parking management system built with Java 17, Jakarta Servlets 6.0,
JSP 3.1 with JSTL, JDBC with the HikariCP connection pool, and a MySQL 8 database, deployed on
Apache Tomcat 10.1. ParkSmart registers vehicle entries, automatically allocates the most
suitable free slot using a *best-fit, lowest-floor-first* algorithm that runs in linear time,
issues printable tickets, calculates parking fees on the server using an hourly tariff stored in
the database, records simulated Cash, UPI and Card payments, and releases the slot — each workflow
executed as a single database transaction. A conditional `UPDATE` claims slots atomically, and
generated columns with unique keys guarantee at database level that a vehicle or slot can never
have two active tickets. The application offers a live colour-coded layout of all floors, a
searchable and paginated history, and a dashboard and analytics pages with charts. The system
follows a layered Model–View–Controller architecture with object-oriented domain modelling
(abstraction, inheritance, polymorphism, composition, generics and a custom exception hierarchy).
It was verified with 58 unit tests, 20 MySQL integration tests (including a ten-thread
concurrency test) and 55 end-to-end HTTP checks against the deployed application, all of which pass.

**Keywords:** parking management, Jakarta EE, Servlet, JSP, JDBC, MySQL, MVC, slot allocation, transactions.

<div style="page-break-after: always;"></div>

# Table of Contents {.unnumbered}

- Abstract
- Chapter 1 Introduction
  - 1.1 Introduction to the Project
  - 1.2 Problem Statement
  - 1.3 Objectives
  - 1.4 Scope
- Chapter 2 System Design
  - 2.1 System Architecture
  - 2.2 Use Case Diagram
  - 2.3 Class Diagram
  - 2.4 Activity Diagram
  - 2.5 Database Design / ER Diagram
  - 2.6 Module Description
- Chapter 3 Implementation
  - 3.1 Technologies and Tools
  - 3.2 Package Structure
  - 3.3 Classes and Interfaces
  - 3.4 Major Modules
  - 3.5 Exception Handling
  - 3.6 Collection Framework Usage
  - 3.7 Database Connectivity
  - 3.8 Important Code Snippets
- Chapter 4 Results and Screenshots
  - 4.1 Main Screen
  - 4.2 Functional Screenshots
  - 4.3 Input/Output Demonstrations
  - 4.4 Error Handling Demonstrations
- References

<div style="page-break-after: always;"></div>

# Chapter 1 Introduction

## 1.1 Introduction to the Project

Urban campuses, malls, hospitals and offices increasingly rely on multi-level parking
structures. A typical facility has several floors with slots of different sizes — narrow slots
suitable only for two-wheelers, standard slots for cars and wide slots for trucks or vans.
Operating such a facility involves recording each arriving vehicle, deciding where it should park,
handing the driver a ticket, calculating the fee when the vehicle leaves, collecting payment, and
keeping an accurate picture of which slots are free.

ParkSmart is an enterprise web application that automates these tasks for the counter operator
and gives the facility manager real-time visibility. It runs in any modern browser, is served by
Apache Tomcat 10.1, and stores all operational data in a MySQL 8 relational database. The
application is organised in the classic layered Model–View–Controller (MVC) style used in Jakarta
EE web applications: servlets act as controllers, JSP pages with JSTL render the views, and plain
Java service and repository classes implement the business rules and data access.

## 1.2 Problem Statement

In many facilities the parking process is still manual or semi-manual. This causes:

1. **Inefficient slot use.** Attendants assign the first free space they see; a motorbike may
   occupy a slot wide enough for a truck, and trucks are later turned away although space exists.
2. **No real-time occupancy information.** Nobody knows exactly how many slots of each size are
   free on each floor, so drivers circle between floors.
3. **Billing errors and disputes.** Fees are calculated by hand from handwritten entry times,
   with inconsistent rounding and no audit trail.
4. **Double allocation and duplicate payments.** When two counters operate simultaneously, the same
   slot can be given to two vehicles, or a ticket can be paid twice.
5. **No history or analytics.** Revenue per day, average stay, busiest floor or vehicle mix are
   unknown, so the manager cannot plan capacity or pricing.

The problem addressed by this project is therefore to design and implement a reliable, concurrent,
web-based system that allocates parking slots optimally, bills consistently, prevents double
allocation and double payment, and provides live and historical information.

## 1.3 Objectives

1. To model the parking domain (vehicles, floors, slots, tickets, payments) using object-oriented
   principles: abstraction, encapsulation, inheritance, polymorphism and composition.
2. To implement an automatic slot allocation algorithm that assigns the smallest compatible slot
   on the lowest floor in O(n) time.
3. To implement a single, testable billing rule (every started hour charged, minimum one hour)
   with exact decimal arithmetic.
4. To guarantee data integrity under concurrent use through database transactions, atomic
   conditional updates, row locks and declarative constraints.
5. To build a responsive web interface with Jakarta Servlets, JSP and JSTL following the MVC and
   Post/Redirect/Get patterns, safe against SQL injection and cross-site scripting.
6. To provide a live parking layout, a searchable history and a dashboard with charts.
7. To verify the system with automated unit, integration and end-to-end tests.

## 1.4 Scope

**Implemented**

- Vehicle entry for three vehicle types (bike, car, truck) with Indian registration-number
  validation (standard and Bharat-series formats) and normalisation.
- Automatic best-fit slot allocation across 3 floors × 20 slots (8 small, 8 medium, 4 large per
  floor; counts are configurable in `seed.sql`).
- Printable parking ticket with ticket code (e.g. `PS-000135`).
- Exit lookup by ticket code or registration number, billing breakdown, simulated payment by
  Cash (with change), UPI (transaction reference) or Card (last four digits only), printable receipt.
- Business rules: one active ticket per vehicle, one active ticket per slot, one payment per
  ticket, registration bound to one vehicle type, maintenance slots never allocated.
- Live parking layout with slot details and a maintenance toggle.
- Records page with filters (registration, ticket, type, status, date range) and pagination.
- Dashboard (8 KPIs, 3 charts, recent activity) and Reports (KPIs, 3 charts, revenue by vehicle type).
- Friendly error handling, including a "database unavailable" page when MySQL is down.
- Responsive design for phones and tablets; works offline (all front-end libraries bundled).

**Limitations (not implemented)**

- No user login, roles or CSRF protection; the system assumes a trusted operator network.
- No waiting queue or advance reservations; entry is refused with a clear message when full.
- No user interface for editing tariffs, floors or slots (they are maintained in the database).
- Payments are simulated; no payment gateway is contacted.
- One facility and one time zone (Asia/Kolkata).
- The two-week history shown in the screenshots is generated sample data (`demo-seed.sql`),
  clearly labelled as such.

<div style="page-break-after: always;"></div>

# Chapter 2 System Design

## 2.1 System Architecture

ParkSmart follows a layered architecture inside a single web application (Figure 2.1).
The browser communicates with Tomcat over HTTP. Every request first passes the `EncodingFilter`,
which enforces UTF-8. A **controller** servlet reads the request parameters, calls exactly one
method of a **service**, stores the results as request attributes and either forwards to a **JSP
view** or redirects. Services contain all business rules and use **repositories** for data access;
repositories execute SQL through JDBC `PreparedStatement`s on connections borrowed from the
**HikariCP** pool. The `TransactionManager` wraps multi-step operations in one transaction.
At start-up, the `AppBootstrap` listener creates the pool, repositories and services once and
stores them in the servlet context (manual dependency injection).

![Figure 2.1: Layered MVC architecture of ParkSmart](../diagrams/architecture.png)

Table 2.1 summarises the responsibilities of each layer.

*Table 2.1: Layers and their responsibilities*

| Layer | Package / location | Responsibility |
|---|---|---|
| View | `WEB-INF/views/*.jsp`, `assets/` | Render HTML from request attributes; no Java code (scriptlets disabled) |
| Controller | `com.parksmart.controller` | Parse parameters, call service, choose view, PRG redirects, error pages |
| Service | `com.parksmart.service`, `service.payment` | Business rules, allocation, billing, payment validation, transactions |
| Repository | `com.parksmart.repository` | SQL through JDBC; mapping rows to objects |
| Model | `com.parksmart.model`, `enums` | Domain objects and data-transfer objects |
| Infrastructure | `com.parksmart.config`, `util` | Connection pool, transactions, bootstrap, validation, formatting |

## 2.2 Use Case Diagram

Two actors use the system (Figure 2.2). The **parking operator** registers entries, looks up
vehicles at exit, records payments, views the layout, records and dashboard. The **facility
manager** additionally toggles slot maintenance and studies the reports. "Register vehicle entry"
always includes slot allocation and ticket printing; "Record payment" includes bill calculation
and receipt printing.

![Figure 2.2: Use case diagram](../diagrams/use-case.png)

## 2.3 Class Diagram

The class design is shown in three parts for readability. Figure 2.3 shows the domain model: the
abstract `Vehicle` class with the concrete subclasses `Bike`, `Car` and `Truck`; `ParkingFloor`,
which is composed of `ParkingSlot` objects; and `ParkingTicket`, which is associated with one
vehicle and one slot and may have one `Payment`. Figure 2.4 shows the service layer, the payment
strategy interface with its three implementations and factory, the generic `Repository<T, ID>`
interface and the `TransactionManager`. Figure 2.5 shows the checked exception hierarchy.

![Figure 2.3: Class diagram — domain model](../diagrams/class-diagram-domain.png)

![Figure 2.4: Class diagram — services, payment strategies and repositories](../diagrams/class-diagram-services.png)

![Figure 2.5: Class diagram — exception hierarchy](../diagrams/class-diagram-exceptions.png)

## 2.4 Activity Diagram

Figure 2.6 shows the vehicle-entry workflow. After validating the input, the service opens a
transaction, locks or creates the vehicle, rejects a vehicle that is already parked, selects the
best slot, and claims it with a conditional update. If another counter claimed the same slot a
moment earlier, the update affects zero rows and the service retries with the next best slot (up
to three attempts). Any failure rolls back the whole transaction.

![Figure 2.6: Activity diagram — vehicle entry and slot allocation](../diagrams/activity-entry.png)

Figure 2.7 shows the exit workflow: the operator finds the active ticket, the bill is quoted, and
on payment the service locks the ticket row, recomputes the amount on the server, validates the
payment details, inserts the payment, completes the ticket and frees the slot in one transaction.

![Figure 2.7: Activity diagram — vehicle exit, billing and payment](../diagrams/activity-exit.png)

## 2.5 Database Design / ER Diagram

The database `parksmart` contains six InnoDB tables (Figure 2.8, Table 2.2).

![Figure 2.8: Entity–relationship diagram](../diagrams/er-diagram.png)

*Table 2.2: Tables and key constraints*

| Table | Purpose | Keys and constraints |
|---|---|---|
| `parking_floors` | Floors of the facility | PK `floor_id`; UNIQUE `floor_number` |
| `parking_slots` | Individual slots | PK `slot_id`; UNIQUE `slot_code`; UNIQUE (`floor_id`, `slot_number`); FK → floors; CHECK on `slot_type`, `status`; index (`status`, `slot_type`) |
| `vehicles` | Vehicles ever seen | PK `vehicle_id`; UNIQUE `registration_number`; CHECK `vehicle_type` |
| `parking_rates` | Hourly tariff per vehicle type | PK `rate_id`; UNIQUE `vehicle_type`; CHECK `hourly_rate > 0` |
| `parking_tickets` | One row per visit | PK `ticket_id`; FKs → vehicles, slots; CHECK status and `exit_time >= entry_time`; generated `active_vehicle_key`, `active_slot_key` with UNIQUE keys; indexes on `entry_time`, `ticket_status` |
| `payments` | One payment per ticket | PK `payment_id`; UNIQUE + FK `ticket_id`; CHECK `amount >= 0`, method |

**Design decisions.** Enumerated columns use `VARCHAR` with `CHECK` constraints whose allowed
values equal the Java enum constant names, so values map one-to-one with `Enum.valueOf`. Money is
stored as `DECIMAL`, never as floating point. Times are `DATETIME` in Indian Standard Time. The
hourly rate is copied onto the ticket at checkout so later tariff changes do not alter old bills.
The schema is in third normal form except for one deliberate denormalisation:
`parking_slots.status`. Whether a slot is occupied could be derived from active tickets, but the
stored status is needed to represent `MAINTENANCE` (which no ticket expresses) and to allow an
atomic claim of a slot. The application always changes it in the same transaction as the ticket.

**Enforcing "one active ticket" rules.** A vehicle may have many tickets over time but only one
*active* ticket; likewise a slot. Many databases support a *partial* unique index
(`UNIQUE … WHERE status = 'ACTIVE'`); MySQL does not. ParkSmart therefore adds two **stored
generated columns** that contain the vehicle id (or slot id) only while the ticket is `ACTIVE` and
`NULL` otherwise, and places a `UNIQUE` key on each. Because a unique index in MySQL permits any
number of `NULL` values, completed tickets never conflict, while a second active ticket for the
same vehicle or slot is rejected by the database itself (Listing 3.1). The integration tests insert
such rows directly with SQL to prove that the database, not only the Java code, enforces the rule.

**Concurrency strategy.** Slot claiming uses an optimistic, conditional update:
`UPDATE parking_slots SET status='OCCUPIED' WHERE slot_id=? AND status='AVAILABLE'`. InnoDB locks
the row while executing the statement, so when two transactions race for the same slot the second
one waits, re-reads the committed row, finds it `OCCUPIED` and updates zero rows. The service
treats a zero row count as "lost the race" and tries the next best slot. The connection pool uses
the READ COMMITTED isolation level so that each retry sees the newest committed data and InnoDB
does not take gap locks (which could otherwise deadlock concurrent first-time vehicle inserts).
For checkout, the ticket row is locked with `SELECT … FOR UPDATE`, which serialises two
simultaneous payments of the same ticket; the `UNIQUE` key on `payments.ticket_id` is a final
safety net against double payment.

## 2.6 Module Description

*Table 2.3: Functional modules*

| # | Module | Main classes | Description |
|---|---|---|---|
| 1 | Vehicle Entry & Allocation | `EntryServlet`, `ParkingService.parkVehicle`, `ParkingAllocationService`, `RegistrationValidator`, `VehicleFactory` | Validates input, creates or reuses the vehicle, enforces one active ticket, chooses the best slot, claims it atomically and issues the ticket. |
| 2 | Ticketing | `TicketServlet`, `ParkingTicket`, `TicketCodes`, `ticket.jsp` | Shows and prints the ticket with the allocation result. |
| 3 | Exit, Billing & Payment | `ExitServlet`, `CheckoutServlet`, `ReceiptServlet`, `BillingService`, `PaymentMethod` strategies | Finds the active ticket, quotes the bill, validates the simulated payment, completes the ticket, frees the slot and prints a receipt. |
| 4 | Parking Layout & Maintenance | `LayoutServlet`, `MaintenanceServlet`, `ParkingFloor`, `ParkingSlotRepository.findLayout` | Colour-coded grid of all slots per floor with details and a maintenance toggle. |
| 5 | Records | `RecordsServlet`, `RecordFilter`, `Page<T>`, `ParkingTicketRepository.search` | Filtered, paginated history of all tickets with live durations. |
| 6 | Dashboard & Reports | `DashboardServlet`, `ReportsServlet`, `ReportService`, `ReportRepository`, `Json` | KPIs, charts and tables computed with aggregate SQL. |

<div style="page-break-after: always;"></div>

# Chapter 3 Implementation

## 3.1 Technologies and Tools

*Table 3.1: Technologies and versions used*

| Category | Technology | Version | Purpose |
|---|---|---|---|
| Language | Java (OpenJDK) | compiled for release 17; tested on 21.0.13 | Application code |
| Web container | Apache Tomcat | 10.1.62 | Jakarta Servlet 6.0 / JSP 3.1 implementation |
| Servlet API | jakarta.servlet-api | 6.0.0 (provided) | Servlets, filters, listeners |
| View | JSP + Jakarta JSTL (API 3.0.2, GlassFish impl. 3.0.1) | 3.1 / 3.0 | Templates without scriptlets |
| Database | MySQL Server (InnoDB) | 8.0.46 | Persistent storage |
| JDBC driver | MySQL Connector/J | 26.10.0 | Database connectivity |
| Connection pool | HikariCP + slf4j-jdk14 | 7.1.0 / 2.0.20 | Pooled connections, logging to java.util.logging |
| Front end | Bootstrap, Bootstrap Icons, Chart.js | 5.3.9, 1.13.2, 4.6.2 | Responsive UI, icons, charts (bundled offline) |
| Testing | JUnit Jupiter, Maven Surefire | 5.14.5, 3.6.1 | Unit and integration tests |
| Build | Apache Maven | 3.9.11 | Dependency management, WAR packaging |
| Other | Git, curl, Chromium (Playwright), Mermaid/PlantUML | — | Version control, HTTP tests, screenshots, diagrams |

## 3.2 Package Structure

```
com.parksmart
├── enums            VehicleType, SlotType, SlotStatus, TicketStatus, PaymentMethodType
├── model            Vehicle (abstract), Bike, Car, Truck, VehicleFactory, ParkingFloor, ParkingSlot,
│                    ParkingTicket, Payment, ParkingRate, BillQuote, ExitPreview, Receipt,
│                    DashboardStats, FloorOccupancy, TypeCount, DailyRevenue, ReportSummary,
│                    TicketRecord, RecordFilter, Page<T>
├── repository       Repository<T,ID>, VehicleRepository, ParkingSlotRepository,
│                    ParkingTicketRepository, PaymentRepository, ParkingRateRepository, ReportRepository
├── service          ParkingService, ParkingAllocationService, BillingService, ReportService
├── service.payment  PaymentMethod, CashPayment, UpiPayment, CardPayment, PaymentDetails, PaymentMethodFactory
├── controller       BaseServlet, EncodingFilter, FlashMessage, DashboardServlet, LayoutServlet,
│                    MaintenanceServlet, EntryServlet, TicketServlet, ExitServlet, CheckoutServlet,
│                    ReceiptServlet, RecordsServlet, ReportsServlet
├── exception        ParkingException + 7 subclasses, DatabaseOperationException
├── config           AppBootstrap, DatabaseConfig, TransactionManager, TransactionCallback
└── util             RegistrationValidator, TicketCodes, Formats, Json
```

The web resources are under `src/main/webapp`: `index.jsp` (redirects to the dashboard),
`assets/css/app.css`, `assets/js/app.js`, the bundled libraries in `assets/vendor`, and
`WEB-INF/web.xml` with all views in `WEB-INF/views` so they cannot be requested directly.

## 3.3 Classes and Interfaces

*Table 3.2: Principal classes and interfaces*

| Class / interface | Kind | Role |
|---|---|---|
| `Vehicle` | abstract class | Common state of all vehicles; abstract `getType()` and `getCompatibleSlotTypes()`; concrete `canParkIn()` |
| `Bike`, `Car`, `Truck` | classes | Ordered slot preferences: [SMALL, MEDIUM, LARGE], [MEDIUM, LARGE], [LARGE] |
| `VehicleFactory` | utility (factory) | Creates the right subclass from a `VehicleType` |
| `ParkingFloor` | class | Owns its `ParkingSlot` list; counts and occupancy percentage |
| `ParkingSlot`, `ParkingTicket`, `Payment` | immutable classes | Domain entities mapped from the database |
| `BillQuote` | immutable value class | Entry, exit, duration, billed hours, rate, amount |
| `Repository<T, ID>` | generic interface | `findById`, `findAll` with a caller-supplied `Connection` |
| `TransactionCallback<R>` | functional interface | Lambda executed inside a transaction |
| `TransactionManager` | class | `inTransaction` (commit/rollback) and `withConnection` |
| `PaymentMethod` | interface (strategy) | `type()`, `validateAndDescribe(details, due)` |
| `CashPayment`, `UpiPayment`, `CardPayment` | classes | Payment validation rules |
| `ParkingAllocationService` | class | Pure best-fit algorithm |
| `BillingService` | class | The only fee calculation |
| `ParkingService` | class | Entry, exit, checkout, maintenance, look-ups (transactional) |
| `ReportService` | class | Dashboard and report statistics |
| `BaseServlet` | abstract servlet | Shared rendering, flash messages, central error handling |
| `AppBootstrap` | `ServletContextListener` | Builds the object graph at start-up, closes the pool at shutdown |

## 3.4 Major Modules

### 3.4.1 Slot allocation algorithm

`ParkingAllocationService.selectBestSlot(vehicle, slots)` receives the available slots of compatible
sizes (already filtered by SQL) and returns an `Optional<ParkingSlot>`. It defensively filters again
— so it never returns an occupied, under-maintenance or incompatible slot even if one were passed
in — and then selects the minimum according to a composite comparator (Listing 3.2):

1. rank of the slot's size in the vehicle's preference list (smallest fitting size first);
2. lowest floor number;
3. lowest slot number.

*Complexity.* The stream visits each of the *n* candidate slots once and keeps only the current
minimum, so the running time is **O(n)** and the extra memory **O(1)**. Sorting the list first would
cost O(n log n) for no benefit, because only the single best slot is needed. `indexOf` on the
preference list is constant time because the list has at most three elements. With 60 slots the
selection takes microseconds; the cost of the database round-trips dominates.

*Rationale.* Giving each vehicle the smallest slot that fits keeps large slots free for trucks
(maximising the number of vehicles that can be accommodated), and preferring the lowest floor and
slot number minimises driving distance and gives operators predictable results. The unit tests
cover every rule, including fall-back from SMALL to MEDIUM to LARGE for bikes and the tie-break.

### 3.4.2 Billing rule

`BillingService.quote(entry, exit, hourlyRate)` is the only place where fees are calculated
(Listing 3.3). The rule is: every started hour is charged, with a minimum of one hour.

> billedHours = max(1, ⌈seconds / 3600⌉), amount = hourlyRate × billedHours (2 decimals, HALF_UP)

The ceiling is computed with integer arithmetic, `(seconds + 3599) / 3600`, to avoid floating
point. Examples: 60 minutes → 1 hour; 0 minutes → 1 hour (minimum); 61 minutes → 2 hours; a car
parked 2 h 15 min at ₹40/h pays 3 × ₹40 = **₹120.00**. An exit time before the entry time or a
missing argument raises `IllegalArgumentException`. The quote shown on the exit page is
informational: at checkout the amount is recomputed on the server from the database rate and the
current time, so a manipulated form cannot change the price (verified by an HTTP test that submits a
forged `amount` field).

### 3.4.3 Vehicle entry

`ParkingService.parkVehicle` (Listing 3.4) validates and normalises the registration number
(`RegistrationValidator`, e.g. `pb 10-ab 1234` → `PB10AB1234`), parses the vehicle type, then in
one transaction: locks the vehicle row with `SELECT … FOR UPDATE` (or inserts a new vehicle),
rejects a registration already stored with another type, rejects a vehicle that already has an
active ticket, loads compatible available slots, selects and claims the best slot, and inserts the
ticket with the entry time taken from an injected `java.time.Clock`. The controller then redirects
to the ticket page (Post/Redirect/Get), so refreshing the page cannot register the vehicle twice.

### 3.4.4 Exit, checkout and payment

`quoteExit` accepts either a ticket code (`PS-000125`, `PS-125`, `125`) or a registration number
and distinguishes "not found" from "already checked out" in its messages. `checkout` locks the
ticket, recomputes the bill, obtains the matching `PaymentMethod` strategy from
`PaymentMethodFactory` (Listing 3.7), validates the input — cash must cover the bill (change is
recorded), a UPI reference must be 8–35 letters or digits, and a card payment accepts exactly the
last four digits (a full card number is never accepted or stored) — and then inserts the payment,
completes the ticket with a snapshot of the billed hours, rate and amount, and frees the slot.

### 3.4.5 Records, dashboard and reports

The records page builds a dynamic `WHERE` clause from the non-empty filters (Listing 3.6) and pages
the results with `LIMIT ? OFFSET ?` (25 rows per page). The dashboard and reports use aggregate SQL
(`COUNT`, `SUM`, `AVG`, `GROUP BY`) in `ReportRepository`. Days without revenue are filled with zero
in Java, and the values for "today" are computed from the application clock and passed as query
parameters, so results do not depend on the database server's time zone. Chart data is serialised
by the small `Json` utility and rendered with Chart.js.

## 3.5 Exception Handling

ParkSmart separates **business errors** from **technical errors**.

*Table 3.3: Exception classes*

| Exception | Type | Raised when |
|---|---|---|
| `ParkingException` | checked (base) | Any business-rule violation; message is safe to display |
| `InvalidVehicleException` | checked | Empty or malformed registration, unknown type, registration known with another type, name too long |
| `DuplicateVehicleException` | checked | Vehicle already has an active ticket |
| `ParkingFullException` | checked | No slot of any size is available |
| `NoCompatibleSlotException` | checked | Free slots exist but none fits the vehicle |
| `SlotUnavailableException` | checked | Slot lost to a concurrent request after three attempts; maintenance change on an occupied slot |
| `InvalidTicketException` | checked | Ticket not found, not active, or already paid |
| `PaymentException` | checked | Invalid or insufficient payment details |
| `DatabaseOperationException` | unchecked | Wraps an `SQLException` (database down, SQL error) |

Business exceptions are **checked**, so the compiler forces each controller to handle them; the
controller displays the message in an alert and re-renders the form with the user's input (HTTP 400).
Technical exceptions are **unchecked**: `TransactionManager` rolls the transaction back and wraps
`SQLException` in `DatabaseOperationException`; `BaseServlet.service()` catches it, logs the complete
stack trace with `java.util.logging`, and shows a generic "Database unavailable" page with HTTP 503.
Any other unexpected `RuntimeException` produces a generic 500 page. `web.xml` maps 404, 405, 500
and `Throwable` to `error.jsp`. As a result, users never see SQL statements or stack traces.
All JDBC resources are closed with try-with-resources, and the pool is closed when the application
is undeployed.

## 3.6 Collection Framework Usage

*Table 3.4: Collections and generics used*

| Collection / feature | Where | What it stores | Why chosen | Complexity | Why not the alternative |
|---|---|---|---|---|---|
| `ArrayList<E>` | repository results, `ParkingFloor.slots`, candidate slots in `parkVehicle` | Rows in SQL order; slots of a floor | Ordered, index-based, cheap iteration | add O(1) amortised, get O(1), `removeIf` O(n) | `LinkedList` has worse locality and O(n) indexing; no middle insertions are needed |
| `EnumMap<K extends Enum, V>` | `ParkingRateRepository.findAllAsMap`, `PaymentMethodFactory.METHODS`, `ReportRepository` status/type counts, entry page free-slot counts | Rate per `VehicleType`; strategy per `PaymentMethodType`; counts per `SlotStatus` | Keys are enum constants: array-backed, compact, iteration in enum order | get/put O(1) | `HashMap` would hash and box keys and iterate in no defined order |
| `LinkedHashMap<K, V>` | `ParkingSlotRepository.findLayout` (floors), `ReportRepository.dailyRevenue`, `RecordFilter.toQueryString`, chart JSON | Floors keyed by id; day → revenue pre-filled with zeros; query parameters | Hash lookup **and** predictable insertion order | get/put O(1) | `HashMap` loses order (floors/days would appear shuffled); `TreeMap` costs O(log n) for no benefit |
| `HashSet<Integer>` | `ParkingService.parkVehicle` (`lostSlots`) | Ids of slots lost to concurrent requests | Fast membership test while filtering candidates | contains O(1) | A `List` would make `contains` O(n) |
| `List<Object>` parameters | `ParkingTicketRepository.search` | Values for the dynamic `?` placeholders, in order | Keeps SQL text and values aligned; all input bound safely | add O(1) | String concatenation of values would allow SQL injection |
| `List.of(...)` (immutable) | slot preferences in `Bike`, `Car`, `Truck` | Ordered preference of slot sizes | Shared, unmodifiable constant | indexOf O(k), k ≤ 3 | A mutable list could be changed by a caller |
| `Collections.unmodifiableList` | `ParkingFloor.getSlots()`, `Page.getItems()` | Read-only views | Encapsulation of internal lists | O(1) wrapper | Returning the internal list would allow outside modification |
| `Optional<T>` | `findById`, `findByRegistration`, `selectBestSlot`, `busiestFloor` | "Maybe a value" | Makes absence explicit; avoids `null` checks and `NullPointerException` | — | Returning `null` is easy to forget to check |
| Generics `Repository<T, ID>` | all repositories | Entity type and key type | One contract for all repositories, compile-time types | — | Separate unrelated interfaces would duplicate method signatures |
| Generics `Page<T>` | records search | One page of any row type | Reusable pagination object | — | A raw list loses page/total metadata |
| Generic method `<R> R inTransaction(TransactionCallback<R>)` | `TransactionManager` | Returns the lambda's result type (`ParkingTicket`, `Payment`, `String`) | No casts, one implementation for all transactions | — | Returning `Object` would need unchecked casts |
| Streams | `selectBestSlot` | Filter + `min` with `Comparator` chain | Declarative single-pass selection | O(n) | Sorting would be O(n log n) |

**Why no `Queue`?** A queue would model vehicles waiting for a slot. ParkSmart deliberately does not
implement a waiting line: when no compatible slot is free, the entry is refused immediately with
`ParkingFullException` or `NoCompatibleSlotException`, which matches how a physical barrier works.
The order in which slots are offered is determined by the comparator, not by insertion order, so a
`PriorityQueue` would also be unnecessary: the single best slot is found in one linear pass, and
the authoritative state lives in the database rather than in an in-memory queue that could diverge
from it across concurrent requests or a server restart.

## 3.7 Database Connectivity

**JDBC and the driver.** The application uses the standard JDBC API (`java.sql`) with MySQL
Connector/J. The URL is
`jdbc:mysql://localhost:3306/parksmart?serverTimezone=Asia/Kolkata&useUnicode=true&characterEncoding=UTF-8`.
Credentials are read by `DatabaseConfig` from `db.properties` on the classpath (excluded from version
control), with environment variables as a fallback.

**Connection pooling.** Opening a MySQL connection involves a TCP handshake and authentication,
which is slow relative to a simple query. `DatabaseConfig` therefore creates a `HikariDataSource`
(maximum 10 connections, 5-second connection timeout, prepared-statement caching). Each request
borrows a connection and returns it by calling `close()`. The pool is configured with
`initializationFailTimeout = -1` so the web application starts even if MySQL is temporarily
unavailable, and with `SET time_zone = '+05:30'` on each new connection so SQL time functions agree
with the application clock.

**PreparedStatement.** Every SQL statement uses `PreparedStatement` with `?` placeholders; user
input is never concatenated into SQL. Even the `IN (?, ?, ?)` list for slot sizes and the dynamic
records filter generate placeholders and bind values separately. This prevents SQL injection and
lets the driver cache statements.

**Transactions.** Repositories never open connections themselves; they receive one as a method
argument. `TransactionManager.inTransaction` (Listing 3.5) borrows a connection, disables
auto-commit, runs the supplied lambda, commits, or rolls back on any exception, and always returns
the connection to the pool. Entry and checkout each consist of several statements that must
succeed or fail together; an integration test forces a failure after the slot has been claimed and
confirms that the slot is still available and no vehicle row was created. Read-only pages use
`withConnection` in auto-commit mode.

**Isolation and locking.** The pool uses READ COMMITTED. Row-level locks taken by
`SELECT … FOR UPDATE` and by the conditional `UPDATE` serialise conflicting operations, and the
unique keys described in Section 2.5 enforce the invariants even if application code were wrong.
The ten-thread concurrency test confirms that exactly one of ten simultaneous entries obtains the
last slot.

## 3.8 Important Code Snippets

*Listing 3.1: Generated columns enforcing one active ticket per vehicle and per slot (`database/schema.sql`)*

```sql
-- Business-rule enforcement (MySQL has no partial unique index):
-- these columns hold the id only while the ticket is ACTIVE, NULL otherwise.
active_vehicle_key BIGINT AS (IF(ticket_status = 'ACTIVE', vehicle_id, NULL)) STORED,
active_slot_key    INT    AS (IF(ticket_status = 'ACTIVE', slot_id,    NULL)) STORED,

PRIMARY KEY (ticket_id),
UNIQUE KEY uq_one_active_ticket_per_vehicle (active_vehicle_key),
UNIQUE KEY uq_one_active_ticket_per_slot    (active_slot_key),
```

*Listing 3.2: Best-fit slot selection (`ParkingAllocationService.java`)*

```java
public Optional<ParkingSlot> selectBestSlot(Vehicle vehicle, List<ParkingSlot> available) {
    if (vehicle == null || available == null || available.isEmpty()) {
        return Optional.empty();
    }
    List<SlotType> preference = vehicle.getCompatibleSlotTypes();

    Comparator<ParkingSlot> bestFit = Comparator
            .comparingInt((ParkingSlot s) -> preference.indexOf(s.getSlotType()))
            .thenComparingInt(ParkingSlot::getFloorNumber)
            .thenComparingInt(ParkingSlot::getSlotNumber);

    return available.stream()
            .filter(s -> s != null && s.isAvailable())          // never OCCUPIED / MAINTENANCE
            .filter(s -> vehicle.canParkIn(s.getSlotType()))    // never an incompatible size
            .min(bestFit);
}
```

*Listing 3.3: The billing rule (`BillingService.java`)*

```java
public BillQuote quote(LocalDateTime entry, LocalDateTime exit, BigDecimal hourlyRate) {
    if (entry == null || exit == null || hourlyRate == null) {
        throw new IllegalArgumentException("entry, exit and hourlyRate are required");
    }
    if (exit.isBefore(entry)) {
        throw new IllegalArgumentException("exit time " + exit + " is before entry time " + entry);
    }
    if (hourlyRate.signum() <= 0) {
        throw new IllegalArgumentException("hourly rate must be positive");
    }
    Duration duration = Duration.between(entry, exit);
    long seconds = duration.getSeconds();
    // ceil(seconds / 3600) with integer arithmetic (avoids floating point)
    long hours = (seconds + SECONDS_PER_HOUR - 1) / SECONDS_PER_HOUR;
    int billedHours = (int) Math.max(1, hours);
    BigDecimal amount = hourlyRate.multiply(BigDecimal.valueOf(billedHours)).setScale(2, RoundingMode.HALF_UP);
    return new BillQuote(entry, exit, duration, billedHours, hourlyRate.setScale(2, RoundingMode.HALF_UP), amount);
}
```

*Listing 3.4: Claiming a slot with retry inside the entry transaction (`ParkingService.java`)*

```java
// 4-5. choose the best slot and claim it; retry if a concurrent request wins it
Set<Integer> lostSlots = new HashSet<>();
for (int attempt = 1; attempt <= MAX_CLAIM_ATTEMPTS; attempt++) {
    List<ParkingSlot> candidates =
            new ArrayList<>(slots.findAvailableByTypes(conn, vehicle.getCompatibleSlotTypes()));
    candidates.removeIf(s -> lostSlots.contains(s.getSlotId()));
    if (candidates.isEmpty()) {
        if (slots.countAvailable(conn) == 0) {
            throw new ParkingFullException("Parking is full. No slots are available right now.");
        }
        throw new NoCompatibleSlotException("No " + compatibleText(vehicle) + " slot is free for a "
                + type.getLabel().toLowerCase() + " right now. Other slot sizes are still available.");
    }
    Optional<ParkingSlot> best = allocation.selectBestSlot(vehicle, candidates);
    if (best.isEmpty()) {
        throw new NoCompatibleSlotException("No suitable slot found for this "
                + type.getLabel().toLowerCase() + ".");
    }
    ParkingSlot slot = best.get();
    if (!slots.claimSlot(conn, slot.getSlotId())) {
        lostSlots.add(slot.getSlotId());   // someone else took it a moment ago
        continue;
    }
```

*Listing 3.5: Atomic conditional update and the transaction template (`ParkingSlotRepository.java`, `TransactionManager.java`)*

```java
public boolean claimSlot(Connection conn, int slotId) throws SQLException {
    try (PreparedStatement ps = conn.prepareStatement(
            "UPDATE parking_slots SET status = 'OCCUPIED' WHERE slot_id = ? AND status = 'AVAILABLE'")) {
        ps.setInt(1, slotId);
        return ps.executeUpdate() == 1;
    }
}
```

```java
public <R> R inTransaction(TransactionCallback<R> work) throws ParkingException {
    Connection conn = null;
    try {
        conn = dataSource.getConnection();
        conn.setAutoCommit(false);
        R result = work.execute(conn);
        conn.commit();
        return result;
    } catch (Exception e) {
        rollbackQuietly(conn);
        throw translate(e);
    } finally {
        closeQuietly(conn);
    }
}
```

*Listing 3.6: Dynamic, fully parameterised search (`ParkingTicketRepository.java`)*

```java
StringBuilder where = new StringBuilder("WHERE 1 = 1 ");
List<Object> params = new ArrayList<>();
if (filter.getRegistration() != null) {
    where.append("AND v.registration_number LIKE ? ");
    params.add("%" + filter.getRegistration() + "%");
}
if (filter.getTicketId() != null) {
    where.append("AND t.ticket_id = ? ");
    params.add(filter.getTicketId());
}
if (filter.getVehicleType() != null) {
    where.append("AND v.vehicle_type = ? ");
    params.add(filter.getVehicleType().name());
}
if (filter.getStatus() != null) {
    where.append("AND t.ticket_status = ? ");
    params.add(filter.getStatus().name());
}
if (filter.getFromDate() != null) {
    where.append("AND t.entry_time >= ? ");
    params.add(filter.getFromDate().atStartOfDay());
}
if (filter.getToDate() != null) {
    where.append("AND t.entry_time < ? ");
    params.add(filter.getToDate().plusDays(1).atStartOfDay());
}

```

*Listing 3.7: Payment strategy factory backed by an EnumMap (`PaymentMethodFactory.java`)*

```java
private static final Map<PaymentMethodType, PaymentMethod> METHODS = new EnumMap<>(PaymentMethodType.class);

static {
    register(new CashPayment());
    register(new UpiPayment());
    register(new CardPayment());
}

private PaymentMethodFactory() {
}

private static void register(PaymentMethod method) {
    METHODS.put(method.type(), method);
}

public static PaymentMethod forType(PaymentMethodType type) {
    PaymentMethod method = METHODS.get(type);
    if (method == null) {
        throw new IllegalArgumentException("Unsupported payment method: " + type);
    }
    return method;
}
```

*Listing 3.8: Thin controller with Post/Redirect/Get (`EntryServlet.java`)*

```java
protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
    String registration = req.getParameter("registrationNumber");
    String type = req.getParameter("vehicleType");
    String name = req.getParameter("customerName");
    try {
        ParkingTicket ticket = parkingService().parkVehicle(registration, type, name);
        flash(req, "success", "Vehicle " + ticket.getVehicle().getRegistrationNumber() + " parked at "
                + ticket.getSlot().getSlotCode() + ". Ticket " + ticket.getTicketCode() + " issued.");
        redirect(req, resp, "/ticket?id=" + ticket.getTicketId() + "&new=1");
    } catch (ParkingException e) {
        req.setAttribute("error", e.getMessage());
        req.setAttribute("errorType", e.getClass().getSimpleName());
        req.setAttribute("formRegistration", registration);
        req.setAttribute("formVehicleType", type);
        req.setAttribute("formCustomerName", name);
        resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        showForm(req, resp);
    }
```

*Listing 3.9: Flash message rendered with JSTL and escaped output (`common/alerts.jspf`)*

```html
<%-- One-time flash message (set by a servlet before a redirect), removed after it is shown. --%>
<c:if test="${not empty sessionScope.flash}">
    <div class="alert alert-${sessionScope.flash.type} alert-dismissible fade show app-alert" role="alert">
        <i class="bi ${sessionScope.flash.type == 'success' ? 'bi-check-circle-fill' : 'bi-exclamation-triangle-fill'} me-2"></i>
        <c:out value="${sessionScope.flash.message}" />
        <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
    </div>
    <c:remove var="flash" scope="session" />
</c:if>
```

<div style="page-break-after: always;"></div>

# Chapter 4 Results and Screenshots

All screenshots were captured from the application deployed on Apache Tomcat 10.1.62 with MySQL
8.0.46, after loading the demonstration data (`reset-demo.sql`). The history (124 completed visits
over 14 days) is generated sample data; the entries, exits and payments shown were performed live
through the user interface.

## 4.1 Main Screen

The dashboard (Figure 4.1) is the landing page. It shows eight key performance indicators — total
slots, occupied, available, occupancy percentage, vehicles parked now, vehicles served, total
revenue and today's revenue in Indian Rupee format — followed by an occupancy doughnut chart, a
floor-wise stacked bar chart, the distribution of currently parked vehicle types, and the eight most
recent tickets. The fixed navigation sidebar gives access to all modules; on phones it collapses
into a slide-in menu.

![Figure 4.1: Dashboard (main screen)](../screenshots/01-dashboard.png)

## 4.2 Functional Screenshots

![Figure 4.2: Parking layout — all floors with colour-coded slots](../screenshots/02-layout-all-floors.png)

![Figure 4.3: Parking layout — Ground Floor tab with per-floor summary](../screenshots/03-layout-ground-floor.png)

![Figure 4.4: Slot details for an occupied slot with a link to exit and billing](../screenshots/04-slot-modal-occupied.png)

![Figure 4.5: Slot details for an available slot with the maintenance toggle](../screenshots/05-slot-modal-maintenance.png)

![Figure 4.6: Vehicle entry form with vehicle-type cards, tariffs and free capacity](../screenshots/06-entry-form.png)

![Figure 4.7: Records — paginated history with status badges and live durations](../screenshots/16-records.png)

![Figure 4.8: Reports and analytics](../screenshots/18-reports.png)

![Figure 4.9: Responsive layout on a phone (Pixel 7 emulation)](../screenshots/20-mobile-layout.png)

## 4.3 Input/Output Demonstrations

*Table 4.1: Input/output demonstrations (performed live; values taken from the screens below)*

| # | Input | Output |
|---|---|---|
| 1 | Registration `pb 11 ab 1234`, type Bike, name Simran Kaur | Normalised to `PB11AB1234`; allocated **F1-S01 · Ground Floor · SMALL**; ticket PS-000135 (Figure 4.10) |
| 2 | Registration `CH01CA5678`, type Car | Allocated **F1-S09 · Ground Floor · MEDIUM** — first free medium slot (Figure 4.11) |
| 3 | Dashboard after the two entries | Occupied 10 → 12, available 49 → 47, occupancy 20 % (Figure 4.12) |
| 4 | Exit lookup `PS-000125` (car parked about 2 h 40 min) | 3 billed hours × ₹40.00 = **₹120.00** (Figure 4.13) |
| 5 | UPI payment, reference `412345678901` | Receipt with amount ₹120.00, method UPI, reference; slot F1-S14 released (Figure 4.14) |
| 6 | Records filter: type Car, status Completed | Only completed car visits listed with amounts and payment methods (Figure 4.15) |

![Figure 4.10: Ticket for the bike — best-fit allocation to a SMALL slot](../screenshots/07-ticket-bike-allocated.png)

![Figure 4.11: Ticket for the car — allocation to a MEDIUM slot](../screenshots/08-ticket-car-allocated.png)

![Figure 4.12: Dashboard updated after the new entries](../screenshots/11-dashboard-after-entries.png)

![Figure 4.13: Exit page with the billing breakdown](../screenshots/12-exit-bill.png)

![Figure 4.14: Payment receipt (UPI)](../screenshots/14-receipt-upi.png)

![Figure 4.15: Records filtered by vehicle type and status](../screenshots/17-records-filtered.png)

## 4.4 Error Handling Demonstrations

*Table 4.2: Error handling demonstrations*

| # | Scenario | System response |
|---|---|---|
| 1 | Registering `PB11AB1234` again while it is parked | "Vehicle PB11AB1234 is already parked at F1-S01 (ticket PS-000135 …)"; form keeps the input (Figure 4.16) |
| 2 | Invalid registration `XYZ12` | "'XYZ12' is not a valid Indian registration number (e.g. PB10AB1234 or 22BH1234AA)." (Figure 4.17) |
| 3 | Cash ₹50 for a ₹120 bill | "Cash received (₹50.00) is less than the amount due (₹120.00)." — nothing saved (Figure 4.18) |
| 4 | Checking out PS-000125 a second time | "Ticket PS-000125 was already checked out on …" with a link to the receipt (Figure 4.19) |
| 5 | Unknown ticket in the URL | Friendly "Ticket not found" page, HTTP 404 (Figure 4.20) |
| 6 | MySQL stopped | "Database unavailable" page, HTTP 503, after the 5-second pool timeout; details only in the server log (verified, see `docs/test-cases.md`, OP-01) |

![Figure 4.16: Duplicate vehicle entry rejected](../screenshots/09-error-duplicate-vehicle.png)

![Figure 4.17: Invalid registration number rejected](../screenshots/10-error-invalid-registration.png)

![Figure 4.18: Insufficient cash payment rejected](../screenshots/13-error-insufficient-cash.png)

![Figure 4.19: Duplicate checkout rejected](../screenshots/15-error-already-checked-out.png)

![Figure 4.20: Friendly 404 page for an unknown ticket](../screenshots/19-error-404.png)

**Test summary.** The automated test suite contains 58 unit tests and 20 MySQL integration tests;
all 78 pass (`mvn verify -Pdb-tests`). The end-to-end script `scripts/http-smoke-test.sh` performs 55
checks against the deployed WAR, covering every page, all three vehicle types, all three payment
methods, duplicate entries and checkouts, validation errors, XSS escaping, maintenance, record
filters and error pages; all 55 pass. The complete test-case table is in `docs/test-cases.md`.

<div style="page-break-after: always;"></div>

# References {.unnumbered}

1. Eclipse Foundation, *Jakarta Servlet Specification, Version 6.0*, Jakarta EE 10, 2022. https://jakarta.ee/specifications/servlet/6.0/
2. Eclipse Foundation, *Jakarta Server Pages Specification, Version 3.1*, 2022. https://jakarta.ee/specifications/pages/3.1/
3. Eclipse Foundation, *Jakarta Standard Tag Library Specification, Version 3.0*, 2022. https://jakarta.ee/specifications/tags/3.0/
4. The Apache Software Foundation, *Apache Tomcat 10.1 Documentation*. https://tomcat.apache.org/tomcat-10.1-doc/
5. Oracle Corporation, *MySQL 8.0 Reference Manual* — sections on InnoDB locking and transaction model, generated columns, CHECK constraints. https://dev.mysql.com/doc/refman/8.0/en/
6. Oracle Corporation, *MySQL Connector/J Developer Guide*. https://dev.mysql.com/doc/connector-j/en/
7. Oracle Corporation, *Java SE 17 API Specification* (`java.sql`, `java.time`, `java.util`). https://docs.oracle.com/en/java/javase/17/docs/api/
8. Oracle Corporation, *The Java Tutorials — JDBC Database Access* and *Collections*. https://docs.oracle.com/javase/tutorial/
9. B. Wooldridge, *HikariCP — A solid, high-performance JDBC connection pool*, GitHub repository. https://github.com/brettwooldridge/HikariCP
10. Bootstrap Team, *Bootstrap 5.3 Documentation*. https://getbootstrap.com/docs/5.3/
11. Chart.js Contributors, *Chart.js Documentation (v4)*. https://www.chartjs.org/docs/latest/
12. The JUnit Team, *JUnit 5 User Guide*. https://junit.org/junit5/docs/current/user-guide/
13. J. Bloch, *Effective Java*, 3rd ed. Boston, MA: Addison-Wesley, 2018.
14. H. Schildt, *Java: The Complete Reference*, 12th ed. New York: McGraw-Hill, 2021.
15. E. Gamma, R. Helm, R. Johnson and J. Vlissides, *Design Patterns: Elements of Reusable Object-Oriented Software*. Reading, MA: Addison-Wesley, 1994.
16. OWASP Foundation, *OWASP Cheat Sheet Series — SQL Injection Prevention; Cross Site Scripting Prevention*. https://cheatsheetseries.owasp.org/
