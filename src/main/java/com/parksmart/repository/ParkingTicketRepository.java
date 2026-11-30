package com.parksmart.repository;

import com.parksmart.enums.PaymentMethodType;
import com.parksmart.enums.TicketStatus;
import com.parksmart.enums.VehicleType;
import com.parksmart.model.Page;
import com.parksmart.model.ParkingSlot;
import com.parksmart.model.ParkingTicket;
import com.parksmart.model.RecordFilter;
import com.parksmart.model.TicketRecord;
import com.parksmart.model.Vehicle;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC access to {@code parking_tickets}, plus the Records search. */
public class ParkingTicketRepository implements Repository<ParkingTicket, Long> {

    /** Ticket joined with its vehicle and slot/floor, so one query builds the full object graph. */
    private static final String SELECT =
            "SELECT t.ticket_id, t.entry_time, t.exit_time, t.ticket_status, t.billed_hours, t.hourly_rate, "
                    + "t.total_amount, "
                    + "v.vehicle_id, v.registration_number, v.vehicle_type, v.customer_name, v.created_at, "
                    + "s.slot_id, s.slot_code, s.floor_id, f.floor_number, f.floor_name, s.slot_number, "
                    + "s.slot_type, s.status "
                    + "FROM parking_tickets t "
                    + "JOIN vehicles v ON v.vehicle_id = t.vehicle_id "
                    + "JOIN parking_slots s ON s.slot_id = t.slot_id "
                    + "JOIN parking_floors f ON f.floor_id = s.floor_id ";

    /** Inserts a new ACTIVE ticket and returns its generated id. */
    public long insert(Connection conn, long vehicleId, int slotId, LocalDateTime entryTime) throws SQLException {
        String sql = "INSERT INTO parking_tickets (vehicle_id, slot_id, entry_time, ticket_status) VALUES (?, ?, ?, 'ACTIVE')";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, vehicleId);
            ps.setInt(2, slotId);
            ps.setObject(3, entryTime);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    @Override
    public Optional<ParkingTicket> findById(Connection conn, Long id) throws SQLException {
        return findById(conn, id, false);
    }

    /**
     * @param forUpdate lock the ticket row until commit, so two checkouts of the same
     *                  ticket are processed one after the other
     */
    public Optional<ParkingTicket> findById(Connection conn, long id, boolean forUpdate) throws SQLException {
        String sql = SELECT + "WHERE t.ticket_id = ?" + (forUpdate ? " FOR UPDATE OF t" : "");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<ParkingTicket> findAll(Connection conn) throws SQLException {
        List<ParkingTicket> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SELECT + "ORDER BY t.ticket_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public Optional<ParkingTicket> findActiveByVehicleId(Connection conn, long vehicleId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT + "WHERE t.vehicle_id = ? AND t.ticket_status = 'ACTIVE'")) {
            ps.setLong(1, vehicleId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public Optional<ParkingTicket> findActiveByRegistration(Connection conn, String registration) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                SELECT + "WHERE v.registration_number = ? AND t.ticket_status = 'ACTIVE'")) {
            ps.setString(1, registration);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Most recent ticket of a vehicle (any status) - used for clearer error messages. */
    public Optional<ParkingTicket> findLatestByRegistration(Connection conn, String registration) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                SELECT + "WHERE v.registration_number = ? ORDER BY t.entry_time DESC, t.ticket_id DESC LIMIT 1")) {
            ps.setString(1, registration);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Closes an ACTIVE ticket with the final bill.
     *
     * @return false if the ticket was not ACTIVE any more (already checked out)
     */
    public boolean complete(Connection conn, long ticketId, LocalDateTime exitTime, int billedHours,
                            BigDecimal hourlyRate, BigDecimal amount) throws SQLException {
        String sql = "UPDATE parking_tickets SET exit_time = ?, ticket_status = 'COMPLETED', billed_hours = ?, "
                + "hourly_rate = ?, total_amount = ? WHERE ticket_id = ? AND ticket_status = 'ACTIVE'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, exitTime);
            ps.setInt(2, billedHours);
            ps.setBigDecimal(3, hourlyRate);
            ps.setBigDecimal(4, amount);
            ps.setLong(5, ticketId);
            return ps.executeUpdate() == 1;
        }
    }

    // ------------------------------------------------------------------ Records search

    private static final String RECORD_FROM =
            "FROM parking_tickets t "
                    + "JOIN vehicles v ON v.vehicle_id = t.vehicle_id "
                    + "JOIN parking_slots s ON s.slot_id = t.slot_id "
                    + "JOIN parking_floors f ON f.floor_id = s.floor_id "
                    + "LEFT JOIN payments p ON p.ticket_id = t.ticket_id ";

    private static final String RECORD_COLUMNS =
            "SELECT t.ticket_id, v.registration_number, v.vehicle_type, v.customer_name, s.slot_code, f.floor_name, "
                    + "t.entry_time, t.exit_time, t.ticket_status, t.total_amount, p.payment_method ";

    /**
     * Paginated, filtered ticket history.
     * <p>
     * The WHERE clause is assembled from the non-null filter fields. Each condition adds
     * a {@code ?} placeholder and its value to {@code params} (an ArrayList kept in the
     * same order), so user input is always bound, never concatenated into SQL.
     */
    public Page<TicketRecord> search(Connection conn, RecordFilter filter, int page, int pageSize) throws SQLException {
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

        long total;
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) " + RECORD_FROM + where)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                total = rs.getLong(1);
            }
        }

        int totalPages = (int) Math.max(1, (total + pageSize - 1) / pageSize);
        int safePage = Math.min(Math.max(1, page), totalPages);
        String sql = RECORD_COLUMNS + RECORD_FROM + where
                + "ORDER BY t.entry_time DESC, t.ticket_id DESC LIMIT ? OFFSET ?";
        List<Object> pageParams = new ArrayList<>(params);
        pageParams.add(pageSize);
        pageParams.add((safePage - 1) * pageSize);

        List<TicketRecord> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, pageParams);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(mapRecord(rs));
                }
            }
        }
        return new Page<>(rows, safePage, pageSize, total);
    }

    /** The latest {@code limit} tickets (entries or exits), newest first, for "Recent activity". */
    public List<TicketRecord> findRecent(Connection conn, int limit) throws SQLException {
        String sql = RECORD_COLUMNS + RECORD_FROM
                + "ORDER BY GREATEST(t.entry_time, COALESCE(t.exit_time, t.entry_time)) DESC, t.ticket_id DESC LIMIT ?";
        List<TicketRecord> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(mapRecord(rs));
                }
            }
        }
        return rows;
    }

    private static void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private static TicketRecord mapRecord(ResultSet rs) throws SQLException {
        String method = rs.getString("payment_method");
        return new TicketRecord(
                rs.getLong("ticket_id"),
                rs.getString("registration_number"),
                VehicleType.valueOf(rs.getString("vehicle_type")),
                rs.getString("customer_name"),
                rs.getString("slot_code"),
                rs.getString("floor_name"),
                rs.getObject("entry_time", LocalDateTime.class),
                rs.getObject("exit_time", LocalDateTime.class),
                TicketStatus.valueOf(rs.getString("ticket_status")),
                rs.getBigDecimal("total_amount"),
                method == null ? null : PaymentMethodType.valueOf(method));
    }

    private static ParkingTicket map(ResultSet rs) throws SQLException {
        Vehicle vehicle = VehicleRepository.map(rs);
        ParkingSlot slot = ParkingSlotRepository.map(rs);
        int hours = rs.getInt("billed_hours");
        Integer billedHours = rs.wasNull() ? null : hours;
        return new ParkingTicket(
                rs.getLong("ticket_id"), vehicle, slot,
                rs.getObject("entry_time", LocalDateTime.class),
                rs.getObject("exit_time", LocalDateTime.class),
                TicketStatus.valueOf(rs.getString("ticket_status")),
                billedHours,
                rs.getBigDecimal("hourly_rate"),
                rs.getBigDecimal("total_amount"));
    }
}
