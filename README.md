# ParkSmart — Smart Multi-Level Parking Management System

UCS553 Enterprise Web Application · Department of Computer Science and Engineering ·
Thapar Institute of Engineering and Technology, Patiala

ParkSmart is a Java web application for operating a multi-level parking facility:
vehicle entry with automatic **best-fit slot allocation**, printable tickets, exit with
**server-side billing**, simulated **Cash / UPI / Card** payments, a live **parking
layout**, searchable **records**, and a **dashboard + reports** with charts.
All data lives in MySQL; every page reads from and writes to the database.

| Layer | Technology |
|---|---|
| Language | Java 17 (`maven.compiler.release=17`, runs on JDK 17/21) |
| Server | Apache Tomcat **10.1.x** (Jakarta Servlet 6.0 / JSP 3.1) |
| Views | JSP + Jakarta JSTL 3.0 (scriptlets disabled) |
| UI | Bootstrap 5.3.9, Bootstrap Icons 1.13.2, Chart.js 4.6.2 — bundled, works offline |
| Database | MySQL 8.x (InnoDB), MySQL Connector/J 26.10.0 |
| Connection pool | HikariCP 7.1.0 (+ slf4j-jdk14) |
| Tests | JUnit 5.14 (unit + MySQL integration) + `scripts/http-smoke-test.sh` |
| Build | Maven 3.9+, `packaging=war`, output `target/ParkSmart.war` |

No Spring, no ORM, no front-end framework: plain Servlets, JSP/JSTL and JDBC.

---

## 1. Prerequisites

| Tool | Version | Check |
|---|---|---|
| JDK | 17 or newer | `java -version` |
| Maven | 3.9 or newer | `mvn -v` |
| MySQL Server | 8.0 or newer (8.4 LTS recommended) | `mysql --version` |
| Apache Tomcat | **10.1.x** (not 9, not 11) | download the *Core* zip/tar.gz from tomcat.apache.org |

> **Why Tomcat 10.1?** Tomcat 10+ uses the `jakarta.*` package names. ParkSmart imports
> `jakarta.servlet.*` only. On Tomcat 9 (which uses `javax.servlet.*`) the app will not
> start — you would see `ClassNotFoundException: jakarta.servlet...` or 404 on every page.

---

## 2. Setup on a fresh machine

### 2.1 Create the database and an application user

Run from the project folder (`ParkSmart/`):

```bash
mysql -u root -p < database/schema.sql
```

```bash
mysql -u root -p parksmart < database/seed.sql
```

Optional — load two weeks of sample history (recommended for the demo):

```bash
mysql -u root -p parksmart < database/demo-seed.sql
```

Create a dedicated user (do not run the app as root). In the `mysql` shell:

```sql
CREATE USER 'parksmart'@'localhost' IDENTIFIED BY 'choose-a-password';
GRANT ALL PRIVILEGES ON parksmart.* TO 'parksmart'@'localhost';
GRANT ALL PRIVILEGES ON parksmart_test.* TO 'parksmart'@'localhost';  -- only for integration tests
FLUSH PRIVILEGES;
```

### 2.2 Configure the connection

```bash
cp src/main/resources/db.properties.example src/main/resources/db.properties
```

Edit `src/main/resources/db.properties` and set `db.user` / `db.password`.
(`db.properties` is git-ignored. Alternatively set the environment variables
`PARKSMART_DB_URL`, `PARKSMART_DB_USER`, `PARKSMART_DB_PASSWORD`.)

On Windows use `copy` instead of `cp`.

### 2.3 Build

```bash
mvn clean package
```

This compiles the code, runs the 58 unit tests and produces `target/ParkSmart.war`.

### 2.4 Deploy to Tomcat

Copy `target/ParkSmart.war` into `<tomcat>/webapps/` and start Tomcat:

```bash
cp target/ParkSmart.war /path/to/apache-tomcat-10.1.x/webapps/
```

```bash
/path/to/apache-tomcat-10.1.x/bin/startup.sh
```

(Windows: `bin\startup.bat`.) Then open **http://localhost:8080/ParkSmart/**

---

## 3. Running from an IDE

**IntelliJ IDEA Ultimate**
1. *File → Open* the `ParkSmart` folder (Maven project is detected).
2. *Run → Edit Configurations → + → Tomcat Server → Local*; point *Application server* to your Tomcat 10.1 folder.
3. *Deployment* tab → *+ Artifact → ParkSmart:war exploded*; set *Application context* to `/ParkSmart`.
4. Run. IntelliJ opens `http://localhost:8080/ParkSmart/`.

**IntelliJ IDEA Community** (no Tomcat integration): run the Maven goal `clean package`
(Maven tool window → Lifecycle), then copy `target/ParkSmart.war` to `tomcat/webapps`
and start Tomcat from a terminal as in 2.4.

**Eclipse IDE for Enterprise Java and Web Developers**
1. *File → Import → Maven → Existing Maven Projects*.
2. *Window → Preferences → Server → Runtime Environments → Add → Apache Tomcat v10.1*.
3. Right-click the project → *Run As → Run on Server*.

---

## 4. Tests

| Command | What runs | Needs MySQL |
|---|---|---|
| `mvn test` | 58 unit tests (allocation, billing, validation, payments, formatting, polymorphism) | no |
| `mvn verify -Pdb-tests` | the 58 unit tests **plus** 20 integration tests against `parksmart_test` (full flow, constraints, 10-thread concurrency, rollback, search) | yes |
| `bash scripts/http-smoke-test.sh` | 55 end-to-end HTTP checks against the deployed app | yes, app deployed |

For the integration tests copy `src/test/resources/db-test.properties.example` to
`db-test.properties` and set the password. They **drop and recreate the tables of
`parksmart_test`** (never the `parksmart` database) and are skipped automatically if
MySQL cannot be reached. Run the HTTP smoke test after `reset-demo.sql` (it expects the
demo data and creates a few tickets).

Results of the last full run are in [`docs/test-cases.md`](docs/test-cases.md).

---

## 5. Demo day

Reset everything to the clean demo state (drops and recreates `parksmart`):

```bash
mysql -u root -p < database/reset-demo.sql
```

then restart Tomcat (or just reload the dashboard). Follow
[`docs/demo-script.md`](docs/demo-script.md). The demo works fully offline: all CSS,
JS, fonts and icons are inside the WAR.

`demo-seed.sql` is generated by `database/tools/generate_demo_seed.py` (deterministic;
all times are relative to `NOW()` so the history is always "the last 14 days").

---

## 6. Project structure

```
ParkSmart/
├── pom.xml
├── database/            schema.sql, seed.sql, demo-seed.sql, reset-demo.sql, tools/
├── scripts/             http-smoke-test.sh
├── src/main/java/com/parksmart/
│   ├── enums/           VehicleType, SlotType, SlotStatus, TicketStatus, PaymentMethodType
│   ├── model/           Vehicle (abstract) + Bike/Car/Truck, ParkingFloor, ParkingSlot, ParkingTicket, Payment, BillQuote, DTOs
│   ├── repository/      Repository<T,ID> + JDBC repositories, ReportRepository
│   ├── service/         ParkingService, ParkingAllocationService, BillingService, ReportService
│   ├── service/payment/ PaymentMethod strategy: Cash/Upi/CardPayment, PaymentMethodFactory
│   ├── controller/      @WebServlet controllers, EncodingFilter, BaseServlet
│   ├── exception/       ParkingException hierarchy, DatabaseOperationException
│   ├── config/          AppBootstrap, DatabaseConfig (HikariCP), TransactionManager
│   └── util/            RegistrationValidator, TicketCodes, Formats, Json
├── src/main/webapp/     index.jsp, assets/ (css, js, vendor), WEB-INF/web.xml, WEB-INF/views/*.jsp
├── src/test/java/       unit tests + integration/ (MySQL)
└── docs/                diagrams/, screenshots/, report/, test-cases.md, demo-script.md, viva-prep.md, oop-concepts.md
```

---

## 7. Troubleshooting

| Symptom | Fix |
|---|---|
| **Port 8080 already in use** (`Address already in use`) | Stop the other program, or change `port="8080"` in `<tomcat>/conf/server.xml`. On Windows: `netstat -ano \| findstr 8080`. |
| Page says **"Database unavailable"** | MySQL is not running or credentials are wrong. Start MySQL; check `db.properties`; the full error is in `<tomcat>/logs/catalina.out` (Windows: `catalina.<date>.log`). |
| `Access denied for user 'parksmart'@'localhost'` in the log | Re-run the `CREATE USER` / `GRANT` statements from 2.1 and match the password in `db.properties`. |
| `Public Key Retrieval is not allowed` | Happens with `caching_sha2_password` users on some setups: add `&allowPublicKeyRetrieval=true&useSSL=false` to `db.url` (local development only). |
| Times are 5 h 30 min off | The app uses Asia/Kolkata (`app.timezone` in `db.properties`; JDBC URL has `serverTimezone=Asia/Kolkata`). Keep both consistent. `demo-seed.sql` sets `time_zone='+05:30'`. |
| ₹ shows as `â‚¹` or `?` | Make sure you built from the provided sources (all JSPs are UTF-8 via `web.xml`), and that the database was created by `schema.sql` (utf8mb4). |
| 404 for every page | WAR not deployed under `/ParkSmart`, or you are using Tomcat 9 (needs 10.1). Check `<tomcat>/logs`. |
| `ClassNotFoundException: javax.servlet...` | A `javax.*` library slipped in — this project must use only `jakarta.*`. |
| Integration tests "skipped" | `parksmart_test` is not reachable — create `db-test.properties` and grant the user rights on `parksmart_test.*`. |

---

## 8. Limitations (not implemented)

- **No login / roles.** Anyone who can open the URL can operate the system. There is no CSRF protection on forms.
- **No waiting queue or reservations.** When the facility (or a compatible size) is full, entry is refused with a clear message.
- **No UI for changing tariffs, floors or slots.** They are edited in `seed.sql` / directly in MySQL (`parking_rates`). Old tickets keep the rate snapshot taken at checkout.
- **Payments are simulated.** No payment gateway is contacted; UPI references and card last-four digits are only validated for format. Full card numbers are never accepted or stored.
- **Single parking facility, single time zone** (Asia/Kolkata).
- **Demo history is generated sample data** (`demo-seed.sql`), clearly marked as such; it is not real usage data.
- No hardware integration (barrier gates, number-plate cameras, ticket printers — printing uses the browser's print dialog).
