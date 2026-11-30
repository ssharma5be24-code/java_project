package com.parksmart.repository;

import com.parksmart.enums.SlotStatus;
import com.parksmart.enums.VehicleType;
import com.parksmart.model.DailyRevenue;
import com.parksmart.model.FloorOccupancy;
import com.parksmart.model.TypeCount;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * All aggregate (GROUP BY / SUM / COUNT) queries for the dashboard and reports.
 * <p>
 * "Today" and date ranges are always passed in from Java (computed from the injected
 * {@link java.time.Clock}) instead of using SQL's {@code CURDATE()}, so results do not
 * depend on the MySQL server's time zone and are testable.
 */
public class ReportRepository {

    /** Slot counts per status; every status is present (0 if none). */
    public Map<SlotStatus, Integer> slotStatusCounts(Connection conn) throws SQLException {
        Map<SlotStatus, Integer> counts = new EnumMap<>(SlotStatus.class);
        for (SlotStatus s : SlotStatus.values()) {
            counts.put(s, 0);
        }
        try (PreparedStatement ps = conn.prepareStatement("SELECT status, COUNT(*) FROM parking_slots GROUP BY status");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(SlotStatus.valueOf(rs.getString(1)), rs.getInt(2));
            }
        }
        return counts;
    }

    /** Number of completed visits (vehicles served). */
    public long completedTicketCount(Connection conn) throws SQLException {
        return queryLong(conn, "SELECT COUNT(*) FROM parking_tickets WHERE ticket_status = 'COMPLETED'");
    }

    public BigDecimal totalRevenue(Connection conn) throws SQLException {
        return queryMoney(conn, "SELECT COALESCE(SUM(amount), 0) FROM payments", null, null);
    }

    /** Revenue of payments made in [from, to). */
    public BigDecimal revenueBetween(Connection conn, LocalDateTime from, LocalDateTime to) throws SQLException {
        return queryMoney(conn, "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE payment_time >= ? AND payment_time < ?",
                from, to);
    }

    /** Number of vehicles that entered in [from, to). */
    public long entriesBetween(Connection conn, LocalDateTime from, LocalDateTime to) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM parking_tickets WHERE entry_time >= ? AND entry_time < ?")) {
            ps.setObject(1, from);
            ps.setObject(2, to);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    public List<FloorOccupancy> floorOccupancy(Connection conn) throws SQLException {
        String sql = "SELECT f.floor_number, f.floor_name, COUNT(s.slot_id) AS total, "
                + "SUM(s.status = 'OCCUPIED') AS occupied, SUM(s.status = 'AVAILABLE') AS available, "
                + "SUM(s.status = 'MAINTENANCE') AS maintenance "
                + "FROM parking_floors f LEFT JOIN parking_slots s ON s.floor_id = f.floor_id "
                + "GROUP BY f.floor_id, f.floor_number, f.floor_name ORDER BY f.floor_number";
        List<FloorOccupancy> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new FloorOccupancy(rs.getInt("floor_number"), rs.getString("floor_name"),
                        rs.getInt("total"), rs.getInt("occupied"), rs.getInt("available"), rs.getInt("maintenance")));
            }
        }
        return list;
    }

    /** Vehicle types of the vehicles parked right now (ACTIVE tickets); all types present. */
    public List<TypeCount> parkedTypeDistribution(Connection conn) throws SQLException {
        return typeDistribution(conn, "SELECT v.vehicle_type, COUNT(*), 0 FROM parking_tickets t "
                + "JOIN vehicles v ON v.vehicle_id = t.vehicle_id WHERE t.ticket_status = 'ACTIVE' GROUP BY v.vehicle_type");
    }

    /** Completed visits and revenue per vehicle type; all types present. */
    public List<TypeCount> servedTypeDistribution(Connection conn) throws SQLException {
        return typeDistribution(conn, "SELECT v.vehicle_type, COUNT(*), COALESCE(SUM(t.total_amount), 0) "
                + "FROM parking_tickets t JOIN vehicles v ON v.vehicle_id = t.vehicle_id "
                + "WHERE t.ticket_status = 'COMPLETED' GROUP BY v.vehicle_type");
    }

    private List<TypeCount> typeDistribution(Connection conn, String sql) throws SQLException {
        Map<VehicleType, TypeCount> byType = new EnumMap<>(VehicleType.class);
        for (VehicleType t : VehicleType.values()) {
            byType.put(t, new TypeCount(t.name(), t.getLabel(), 0, BigDecimal.ZERO));
        }
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                VehicleType t = VehicleType.valueOf(rs.getString(1));
                byType.put(t, new TypeCount(t.name(), t.getLabel(), rs.getLong(2), rs.getBigDecimal(3)));
            }
        }
        return new ArrayList<>(byType.values());
    }

    /**
     * Revenue per day for {@code days} days ending on {@code lastDay} (inclusive).
     * Days without payments are filled with zero: a LinkedHashMap is pre-filled with
     * every date in order, then the SQL results overwrite the days that have data.
     */
    public List<DailyRevenue> dailyRevenue(Connection conn, LocalDate lastDay, int days) throws SQLException {
        LocalDate first = lastDay.minusDays(days - 1L);
        Map<LocalDate, DailyRevenue> byDay = new LinkedHashMap<>();
        for (LocalDate d = first; !d.isAfter(lastDay); d = d.plusDays(1)) {
            byDay.put(d, new DailyRevenue(d, BigDecimal.ZERO, 0));
        }
        String sql = "SELECT DATE(payment_time) AS day, SUM(amount), COUNT(*) FROM payments "
                + "WHERE payment_time >= ? AND payment_time < ? GROUP BY DATE(payment_time)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, first.atStartOfDay());
            ps.setObject(2, lastDay.plusDays(1).atStartOfDay());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDate day = rs.getObject("day", LocalDate.class);
                    byDay.put(day, new DailyRevenue(day, rs.getBigDecimal(2), rs.getLong(3)));
                }
            }
        }
        return new ArrayList<>(byDay.values());
    }

    /** Floor with the most completed visits: [floor name, ticket count]. */
    public Optional<Map.Entry<String, Long>> busiestFloor(Connection conn) throws SQLException {
        String sql = "SELECT f.floor_name, COUNT(*) AS served FROM parking_tickets t "
                + "JOIN parking_slots s ON s.slot_id = t.slot_id JOIN parking_floors f ON f.floor_id = s.floor_id "
                + "WHERE t.ticket_status = 'COMPLETED' GROUP BY f.floor_id, f.floor_name "
                + "ORDER BY served DESC, f.floor_id LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return Optional.of(Map.entry(rs.getString(1), rs.getLong(2)));
            }
            return Optional.empty();
        }
    }

    /** Average length of completed visits, or empty if there are none. */
    public Optional<Duration> averageStay(Connection conn) throws SQLException {
        String sql = "SELECT AVG(TIMESTAMPDIFF(SECOND, entry_time, exit_time)) FROM parking_tickets "
                + "WHERE ticket_status = 'COMPLETED'";
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            BigDecimal avg = rs.getBigDecimal(1);
            return avg == null ? Optional.empty() : Optional.of(Duration.ofSeconds(avg.longValue()));
        }
    }

    private static long queryLong(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static BigDecimal queryMoney(Connection conn, String sql, LocalDateTime from, LocalDateTime to)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (from != null) {
                ps.setObject(1, from);
                ps.setObject(2, to);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1).setScale(2);
            }
        }
    }
}
