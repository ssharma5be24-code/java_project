package com.parksmart.integration;

import com.parksmart.config.TransactionManager;
import com.parksmart.enums.PaymentMethodType;
import com.parksmart.enums.SlotType;
import com.parksmart.enums.TicketStatus;
import com.parksmart.enums.VehicleType;
import com.parksmart.exception.DatabaseOperationException;
import com.parksmart.exception.DuplicateVehicleException;
import com.parksmart.exception.InvalidTicketException;
import com.parksmart.exception.InvalidVehicleException;
import com.parksmart.exception.NoCompatibleSlotException;
import com.parksmart.exception.ParkingFullException;
import com.parksmart.exception.PaymentException;
import com.parksmart.exception.SlotUnavailableException;
import com.parksmart.model.ExitPreview;
import com.parksmart.model.Page;
import com.parksmart.model.ParkingTicket;
import com.parksmart.model.Payment;
import com.parksmart.model.RecordFilter;
import com.parksmart.model.TicketRecord;
import com.parksmart.repository.ParkingRateRepository;
import com.parksmart.repository.ParkingSlotRepository;
import com.parksmart.repository.ParkingTicketRepository;
import com.parksmart.repository.PaymentRepository;
import com.parksmart.repository.ReportRepository;
import com.parksmart.repository.VehicleRepository;
import com.parksmart.service.BillingService;
import com.parksmart.service.ParkingAllocationService;
import com.parksmart.service.ParkingService;
import com.parksmart.service.ReportService;
import com.parksmart.service.payment.PaymentDetails;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Integration tests against a real MySQL database ({@code parksmart_test}).
 * Run with {@code mvn verify -Pdb-tests}. Skipped automatically when MySQL is unreachable.
 */
@Tag("db")
class ParkingServiceDbTest {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static HikariDataSource ds;

    private MutableClock clock;
    private ParkingService service;
    private ReportService reports;
    private TransactionManager tx;

    @BeforeAll
    static void connect() {
        ds = DbTestSupport.tryConnect();
    }

    @AfterAll
    static void close() {
        if (ds != null) {
            ds.close();
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        assumeTrue(ds != null, "MySQL test database not reachable");
        DbTestSupport.resetSchema(ds);
        clock = new MutableClock(LocalDateTime.of(2026, 11, 30, 10, 0).atZone(IST).toInstant(), IST);
        tx = new TransactionManager(ds);
        service = newService(new ParkingTicketRepository());
        reports = new ReportService(tx, new ReportRepository(), clock);
    }

    private ParkingService newService(ParkingTicketRepository ticketRepo) {
        return new ParkingService(tx, new VehicleRepository(), new ParkingSlotRepository(), ticketRepo,
                new PaymentRepository(), new ParkingRateRepository(), new ParkingAllocationService(),
                new BillingService(), clock);
    }

    // ---------------------------------------------------------------- helpers

    private String slotStatus(String slotCode) throws SQLException {
        return queryString("SELECT status FROM parking_slots WHERE slot_code = ?", slotCode);
    }

    private String queryString(String sql, Object... params) throws SQLException {
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private long count(String sql) throws SQLException {
        return Long.parseLong(queryString(sql));
    }

    private void exec(String sql) throws SQLException {
        try (Connection c = ds.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    // ---------------------------------------------------------------- tests

    @Test
    void fullEntryToCheckoutFlow() throws Exception {
        ParkingTicket t = service.parkVehicle("pb 10-ab 1234", "CAR", "Test Driver");
        assertEquals("F1-S09", t.getSlot().getSlotCode(), "car gets first MEDIUM slot on lowest floor");
        assertEquals("OCCUPIED", slotStatus("F1-S09"));
        assertEquals("PB10AB1234", t.getVehicle().getRegistrationNumber());

        clock.advance(Duration.ofMinutes(135)); // 2 h 15 min
        ExitPreview preview = service.quoteExit(t.getTicketCode());
        assertEquals(3, preview.getQuote().getBilledHours());
        assertEquals(new BigDecimal("120.00"), preview.getQuote().getAmount());
        assertEquals(t.getTicketId(), service.quoteExit("PB10AB1234").getTicket().getTicketId(), "lookup by registration");

        Payment p = service.checkout(t.getTicketId(), PaymentMethodType.CASH, new PaymentDetails(null, "200"));
        assertNotNull(p.getPaymentId());
        assertEquals(new BigDecimal("120.00"), p.getAmount());
        assertEquals("Tendered ₹200.00, change ₹80.00", p.getReference());

        assertEquals("AVAILABLE", slotStatus("F1-S09"), "slot released");
        assertEquals("COMPLETED", queryString("SELECT ticket_status FROM parking_tickets WHERE ticket_id = ?", t.getTicketId()));
        assertEquals("120.00", queryString("SELECT total_amount FROM parking_tickets WHERE ticket_id = ?", t.getTicketId()));
        assertEquals("3", queryString("SELECT billed_hours FROM parking_tickets WHERE ticket_id = ?", t.getTicketId()));
        assertEquals("120.00", queryString("SELECT amount FROM payments WHERE ticket_id = ?", t.getTicketId()));
        assertEquals("120.00", reports.dashboardStats().getTodayRevenue().toPlainString());
        assertEquals(1, reports.dashboardStats().getVehiclesServed());
    }

    @Test
    void bestFitAllocationPerVehicleType() throws Exception {
        assertEquals("F1-S01", service.parkVehicle("PB10AA0001", "BIKE", null).getSlot().getSlotCode());
        assertEquals("F1-S09", service.parkVehicle("PB10AA0002", "CAR", null).getSlot().getSlotCode());
        assertEquals("F1-S17", service.parkVehicle("PB10AA0003", "TRUCK", null).getSlot().getSlotCode());
        assertEquals("F1-S02", service.parkVehicle("PB10AA0004", "BIKE", null).getSlot().getSlotCode());
    }

    @Test
    void duplicateActiveVehicleIsRejected() throws Exception {
        service.parkVehicle("PB10AB1234", "CAR", null);
        DuplicateVehicleException e = assertThrows(DuplicateVehicleException.class,
                () -> service.parkVehicle("PB10AB1234", "CAR", null));
        assertTrue(e.getMessage().contains("already parked"));
        assertEquals(1, count("SELECT COUNT(*) FROM parking_tickets"));
        assertEquals(1, count("SELECT COUNT(*) FROM parking_slots WHERE status = 'OCCUPIED'"));
    }

    @Test
    void registrationKnownWithAnotherTypeIsRejected() throws Exception {
        ParkingTicket t = service.parkVehicle("PB10AB1234", "CAR", null);
        service.checkout(t.getTicketId(), PaymentMethodType.CARD, new PaymentDetails("4242", null));
        InvalidVehicleException e = assertThrows(InvalidVehicleException.class,
                () -> service.parkVehicle("PB10AB1234", "TRUCK", null));
        assertTrue(e.getMessage().contains("already registered as a CAR"), e.getMessage());
    }

    @Test
    void returningVehicleCanParkAgainAfterCheckout() throws Exception {
        ParkingTicket t1 = service.parkVehicle("PB10AB1234", "BIKE", null);
        service.checkout(t1.getTicketId(), PaymentMethodType.UPI, new PaymentDetails("412345678901", null));
        ParkingTicket t2 = service.parkVehicle("PB10AB1234", "BIKE", "Now Named");
        assertTrue(t2.getTicketId() > t1.getTicketId());
        assertEquals(1, count("SELECT COUNT(*) FROM vehicles"));
        assertEquals("Now Named", queryString("SELECT customer_name FROM vehicles"));
    }

    @Test
    void duplicateCheckoutIsRejected() throws Exception {
        ParkingTicket t = service.parkVehicle("PB10AB1234", "CAR", null);
        service.checkout(t.getTicketId(), PaymentMethodType.UPI, new PaymentDetails("412345678901", null));
        InvalidTicketException e = assertThrows(InvalidTicketException.class,
                () -> service.checkout(t.getTicketId(), PaymentMethodType.UPI, new PaymentDetails("412345678901", null)));
        assertTrue(e.getMessage().contains("already checked out"));
        assertEquals(1, count("SELECT COUNT(*) FROM payments"));
    }

    @Test
    void invalidPaymentRollsBackAndKeepsTicketActive() throws Exception {
        ParkingTicket t = service.parkVehicle("PB10AB1234", "CAR", null);
        assertThrows(PaymentException.class,
                () -> service.checkout(t.getTicketId(), PaymentMethodType.CASH, new PaymentDetails(null, "10")));
        assertEquals("ACTIVE", queryString("SELECT ticket_status FROM parking_tickets"));
        assertEquals(0, count("SELECT COUNT(*) FROM payments"));
        assertEquals("OCCUPIED", slotStatus("F1-S09"));
    }

    @Test
    void secondPaymentForSameTicketViolatesUniqueKey() throws Exception {
        ParkingTicket t = service.parkVehicle("PB10AB1234", "CAR", null);
        service.checkout(t.getTicketId(), PaymentMethodType.CARD, new PaymentDetails("1111", null));
        assertThrows(SQLIntegrityConstraintViolationException.class, () -> exec(
                "INSERT INTO payments (ticket_id, amount, payment_method, payment_time) VALUES ("
                        + t.getTicketId() + ", 40.00, 'CASH', NOW())"));
    }

    @Test
    void sqlEnforcesOneActiveTicketPerVehicleAndPerSlot() throws Exception {
        ParkingTicket t = service.parkVehicle("PB10AB1234", "CAR", null);
        long vehicleId = t.getVehicle().getId();
        int slotId = t.getSlot().getSlotId();
        exec("INSERT INTO vehicles (registration_number, vehicle_type) VALUES ('PB10ZZ9999', 'CAR')");
        long other = Long.parseLong(queryString("SELECT vehicle_id FROM vehicles WHERE registration_number = 'PB10ZZ9999'"));
        // same vehicle, another slot, ACTIVE -> rejected
        assertThrows(SQLIntegrityConstraintViolationException.class, () -> exec(
                "INSERT INTO parking_tickets (vehicle_id, slot_id, entry_time, ticket_status) VALUES ("
                        + vehicleId + ", " + (slotId + 1) + ", NOW(), 'ACTIVE')"));
        // same slot, another vehicle, ACTIVE -> rejected
        assertThrows(SQLIntegrityConstraintViolationException.class, () -> exec(
                "INSERT INTO parking_tickets (vehicle_id, slot_id, entry_time, ticket_status) VALUES ("
                        + other + ", " + slotId + ", NOW(), 'ACTIVE')"));
        // COMPLETED history rows for the same vehicle/slot are allowed (generated key is NULL)
        exec("INSERT INTO parking_tickets (vehicle_id, slot_id, entry_time, exit_time, ticket_status) VALUES ("
                + vehicleId + ", " + slotId + ", NOW() - INTERVAL 2 HOUR, NOW() - INTERVAL 1 HOUR, 'COMPLETED')");
        exec("INSERT INTO parking_tickets (vehicle_id, slot_id, entry_time, exit_time, ticket_status) VALUES ("
                + vehicleId + ", " + slotId + ", NOW() - INTERVAL 4 HOUR, NOW() - INTERVAL 3 HOUR, 'COMPLETED')");
        assertEquals(3, count("SELECT COUNT(*) FROM parking_tickets"));
    }

    @Test
    void checkConstraintsAndForeignKeysAreEnforced() {
        // FK: ticket for a vehicle that does not exist
        assertThrows(SQLIntegrityConstraintViolationException.class, () -> exec(
                "INSERT INTO parking_tickets (vehicle_id, slot_id, entry_time, ticket_status) VALUES (999999, 1, NOW(), 'ACTIVE')"));
        // CHECK: unknown vehicle type
        assertThrows(SQLException.class, () -> exec(
                "INSERT INTO vehicles (registration_number, vehicle_type) VALUES ('PB10AB0001', 'BUS')"));
        // CHECK: negative rate
        assertThrows(SQLException.class, () -> exec("UPDATE parking_rates SET hourly_rate = -5 WHERE vehicle_type = 'CAR'"));
    }

    @Test
    void facilityFullThrowsParkingFull() throws Exception {
        exec("UPDATE parking_slots SET status = 'OCCUPIED'");
        assertThrows(ParkingFullException.class, () -> service.parkVehicle("PB10AB1234", "BIKE", null));
        assertEquals(0, count("SELECT COUNT(*) FROM parking_tickets"));
        assertEquals(0, count("SELECT COUNT(*) FROM vehicles"), "vehicle insert rolled back too");
    }

    @Test
    void noCompatibleSlotForTruck() throws Exception {
        exec("UPDATE parking_slots SET status = 'MAINTENANCE' WHERE slot_type = 'LARGE'");
        NoCompatibleSlotException e = assertThrows(NoCompatibleSlotException.class,
                () -> service.parkVehicle("HR55AB1234", "TRUCK", null));
        assertTrue(e.getMessage().contains("LARGE"));
        // a bike still parks fine
        assertEquals(SlotType.SMALL, service.parkVehicle("PB10AB1234", "BIKE", null).getSlot().getSlotType());
    }

    @Test
    void concurrentEntriesNeverDoubleAllocateTheLastSlot() throws Exception {
        // leave exactly one slot that a car can use
        exec("UPDATE parking_slots SET status = 'MAINTENANCE' WHERE slot_code <> 'F2-S12'");
        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<String>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            String reg = String.format("PB10CC%04d", i + 1);
            Callable<String> task = () -> {
                start.await();
                try {
                    return "OK " + service.parkVehicle(reg, "CAR", null).getSlot().getSlotCode();
                } catch (ParkingFullException | SlotUnavailableException | NoCompatibleSlotException e) {
                    return "REJECTED " + e.getClass().getSimpleName();
                }
            };
            results.add(pool.submit(task));
        }
        start.countDown(); // release all threads at once
        int ok = 0;
        int rejected = 0;
        for (Future<String> f : results) {
            String r = f.get();
            if (r.startsWith("OK")) {
                ok++;
                assertEquals("OK F2-S12", r);
            } else {
                rejected++;
            }
        }
        pool.shutdown();
        assertEquals(1, ok, "exactly one car gets the last slot");
        assertEquals(threads - 1, rejected);
        assertEquals(1, count("SELECT COUNT(*) FROM parking_tickets WHERE ticket_status = 'ACTIVE'"));
        assertEquals(1, count("SELECT COUNT(*) FROM parking_tickets WHERE slot_id = (SELECT slot_id FROM parking_slots WHERE slot_code = 'F2-S12')"));
    }

    @Test
    void failureAfterSlotClaimRollsBackEverything() throws Exception {
        ParkingTicketRepository failing = new ParkingTicketRepository() {
            @Override
            public long insert(Connection conn, long vehicleId, int slotId, LocalDateTime entryTime) throws SQLException {
                throw new SQLException("Simulated failure after the slot was claimed");
            }
        };
        ParkingService broken = newService(failing);
        assertThrows(DatabaseOperationException.class, () -> broken.parkVehicle("PB10AB1234", "CAR", null));
        assertEquals("AVAILABLE", slotStatus("F1-S09"), "slot claim rolled back");
        assertEquals(0, count("SELECT COUNT(*) FROM vehicles"), "vehicle insert rolled back");
        assertEquals(60, count("SELECT COUNT(*) FROM parking_slots WHERE status = 'AVAILABLE'"));
    }

    @Test
    void transactionManagerRollsBackOnException() throws Exception {
        ParkingSlotRepository slots = new ParkingSlotRepository();
        assertThrows(IllegalStateException.class, () -> tx.inTransaction(conn -> {
            assertTrue(slots.claimSlot(conn, 1));
            throw new IllegalStateException("boom");
        }));
        assertEquals("AVAILABLE", slotStatus("F1-S01"));
    }

    @Test
    void exitLookupErrors() throws Exception {
        InvalidTicketException notFound = assertThrows(InvalidTicketException.class, () -> service.quoteExit("PS-999"));
        assertTrue(notFound.getMessage().contains("No ticket PS-000999"));
        assertThrows(InvalidTicketException.class, () -> service.quoteExit("PB99ZZ9999"));
        assertThrows(InvalidTicketException.class, () -> service.quoteExit("hello"));
        assertThrows(InvalidTicketException.class, () -> service.quoteExit(" "));

        ParkingTicket t = service.parkVehicle("PB10AB1234", "CAR", null);
        service.checkout(t.getTicketId(), PaymentMethodType.CARD, new PaymentDetails("1234", null));
        InvalidTicketException done = assertThrows(InvalidTicketException.class, () -> service.quoteExit(t.getTicketCode()));
        assertTrue(done.getMessage().contains("already checked out"));
        InvalidTicketException byReg = assertThrows(InvalidTicketException.class, () -> service.quoteExit("PB10AB1234"));
        assertTrue(byReg.getMessage().contains("not parked now"));
    }

    @Test
    void maintenanceToggle() throws Exception {
        int slotId = Integer.parseInt(queryString("SELECT slot_id FROM parking_slots WHERE slot_code = 'F1-S01'"));
        assertEquals("F1-S01", service.setSlotMaintenance(slotId, true));
        assertEquals("MAINTENANCE", slotStatus("F1-S01"));
        assertEquals("F1-S02", service.parkVehicle("PB10AB1234", "BIKE", null).getSlot().getSlotCode(),
                "maintenance slot skipped");
        assertThrows(SlotUnavailableException.class, () -> service.setSlotMaintenance(slotId, true));
        service.setSlotMaintenance(slotId, false);
        assertEquals("AVAILABLE", slotStatus("F1-S01"));
        int occupied = Integer.parseInt(queryString("SELECT slot_id FROM parking_slots WHERE slot_code = 'F1-S02'"));
        assertThrows(SlotUnavailableException.class, () -> service.setSlotMaintenance(occupied, true));
    }

    @Test
    void recordsSearchFilters() throws Exception {
        ParkingTicket bike = service.parkVehicle("PB10AB0001", "BIKE", null);
        ParkingTicket car = service.parkVehicle("CH01XY0002", "CAR", null);
        service.parkVehicle("HR26TR0003", "TRUCK", null);
        clock.advance(Duration.ofMinutes(30));
        service.checkout(car.getTicketId(), PaymentMethodType.UPI, new PaymentDetails("ABCDEFGH12", null));

        assertEquals(3, search(new RecordFilter()).getTotalCount());

        RecordFilter byReg = new RecordFilter();
        byReg.setRegistration("CH01");
        Page<TicketRecord> r = search(byReg);
        assertEquals(1, r.getTotalCount());
        assertEquals(PaymentMethodType.UPI, r.getItems().get(0).getPaymentMethod());

        RecordFilter byTicket = new RecordFilter();
        byTicket.setTicketId(bike.getTicketId());
        assertEquals("PB10AB0001", search(byTicket).getItems().get(0).getRegistrationNumber());

        RecordFilter byType = new RecordFilter();
        byType.setVehicleType(VehicleType.TRUCK);
        assertEquals(1, search(byType).getTotalCount());

        RecordFilter active = new RecordFilter();
        active.setStatus(TicketStatus.ACTIVE);
        assertEquals(2, search(active).getTotalCount());
        RecordFilter completed = new RecordFilter();
        completed.setStatus(TicketStatus.COMPLETED);
        assertEquals(1, search(completed).getTotalCount());

        RecordFilter today = new RecordFilter();
        today.setFromDate(LocalDate.of(2026, 11, 30));
        today.setToDate(LocalDate.of(2026, 11, 30));
        assertEquals(3, search(today).getTotalCount());
        RecordFilter yesterday = new RecordFilter();
        yesterday.setToDate(LocalDate.of(2026, 11, 29));
        assertEquals(0, search(yesterday).getTotalCount());
        assertFalse(search(yesterday).isHasNext());
    }

    @Test
    void paginationSplitsResults() throws Exception {
        for (int i = 1; i <= 7; i++) {
            service.parkVehicle(String.format("PB10PG%04d", i), "BIKE", null);
        }
        Page<TicketRecord> p1 = service.searchRecords(new RecordFilter(), 1, 3);
        assertEquals(3, p1.getItems().size());
        assertEquals(3, p1.getTotalPages());
        Page<TicketRecord> p3 = service.searchRecords(new RecordFilter(), 3, 3);
        assertEquals(1, p3.getItems().size());
        assertEquals(3, service.searchRecords(new RecordFilter(), 99, 3).getPage(), "page clamped to last page");
    }

    @Test
    void reportsAggregate() throws Exception {
        ParkingTicket t = service.parkVehicle("PB10AB1234", "TRUCK", null);
        service.parkVehicle("PB10AB1235", "BIKE", null);
        clock.advance(Duration.ofMinutes(61));
        service.checkout(t.getTicketId(), PaymentMethodType.CASH, new PaymentDetails(null, "140"));
        assertEquals(new BigDecimal("140.00"), reports.dashboardStats().getTotalRevenue());
        assertEquals(1, reports.dashboardStats().getOccupiedSlots());
        assertEquals(7, reports.dailyRevenue(7).size());
        assertEquals(new BigDecimal("140.00"), reports.dailyRevenue(7).get(6).getAmount());
        assertEquals("Ground Floor", reports.reportSummary().getBusiestFloorName());
        assertEquals(Duration.ofMinutes(61), reports.reportSummary().getAverageStay());
    }

    private Page<TicketRecord> search(RecordFilter f) {
        return service.searchRecords(f, 1, 25);
    }
}
