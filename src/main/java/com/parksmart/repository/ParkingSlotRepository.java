package com.parksmart.repository;

import com.parksmart.enums.SlotStatus;
import com.parksmart.enums.SlotType;
import com.parksmart.model.ParkingFloor;
import com.parksmart.model.ParkingSlot;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * JDBC access to {@code parking_slots} (joined with {@code parking_floors}).
 * <p>
 * {@link #claimSlot} is the heart of the concurrency strategy: a conditional UPDATE
 * that only succeeds if the slot is still AVAILABLE. MySQL executes it atomically, so
 * if two requests race for the same slot, exactly one sees "1 row updated".
 */
public class ParkingSlotRepository implements Repository<ParkingSlot, Integer> {

    private static final String SELECT =
            "SELECT s.slot_id, s.slot_code, s.floor_id, f.floor_number, f.floor_name, s.slot_number, "
                    + "s.slot_type, s.status FROM parking_slots s JOIN parking_floors f ON f.floor_id = s.floor_id ";

    @Override
    public Optional<ParkingSlot> findById(Connection conn, Integer id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT + "WHERE s.slot_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<ParkingSlot> findAll(Connection conn) throws SQLException {
        List<ParkingSlot> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SELECT + "ORDER BY f.floor_number, s.slot_number");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    /** All AVAILABLE slots whose size is in {@code types}, lowest floor/slot first. */
    public List<ParkingSlot> findAvailableByTypes(Connection conn, Collection<SlotType> types) throws SQLException {
        if (types == null || types.isEmpty()) {
            return Collections.emptyList();
        }
        // Build "IN (?, ?, ?)" with one placeholder per type - values are still bound, never concatenated.
        String placeholders = String.join(", ", Collections.nCopies(types.size(), "?"));
        String sql = SELECT + "WHERE s.status = 'AVAILABLE' AND s.slot_type IN (" + placeholders + ") "
                + "ORDER BY f.floor_number, s.slot_number";
        List<ParkingSlot> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            for (SlotType t : types) {
                ps.setString(i++, t.name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    /**
     * Atomically marks the slot OCCUPIED <b>only if it is still AVAILABLE</b>.
     *
     * @return true if this transaction won the slot, false if someone else took it first
     */
    public boolean claimSlot(Connection conn, int slotId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE parking_slots SET status = 'OCCUPIED' WHERE slot_id = ? AND status = 'AVAILABLE'")) {
            ps.setInt(1, slotId);
            return ps.executeUpdate() == 1;
        }
    }

    /** OCCUPIED -> AVAILABLE. Returns false if the slot was not occupied. */
    public boolean releaseSlot(Connection conn, int slotId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE parking_slots SET status = 'AVAILABLE' WHERE slot_id = ? AND status = 'OCCUPIED'")) {
            ps.setInt(1, slotId);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * AVAILABLE -> MAINTENANCE ({@code enable=true}) or MAINTENANCE -> AVAILABLE.
     * An OCCUPIED slot is never changed.
     *
     * @return true if the status changed
     */
    public boolean setMaintenance(Connection conn, int slotId, boolean enable) throws SQLException {
        String sql = enable
                ? "UPDATE parking_slots SET status = 'MAINTENANCE' WHERE slot_id = ? AND status = 'AVAILABLE'"
                : "UPDATE parking_slots SET status = 'AVAILABLE' WHERE slot_id = ? AND status = 'MAINTENANCE'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, slotId);
            return ps.executeUpdate() == 1;
        }
    }

    public int countAvailable(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT COUNT(*) FROM parking_slots WHERE status = 'AVAILABLE'");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /**
     * Loads every floor with its slots and, for occupied slots, the parked vehicle's
     * registration and ticket id (LEFT JOIN on the ACTIVE ticket).
     * <p>
     * A {@link LinkedHashMap} groups slots by floor id while keeping floors in the
     * SQL order (floor number), giving O(1) lookup per row.
     */
    public List<ParkingFloor> findLayout(Connection conn) throws SQLException {
        String sql = "SELECT s.slot_id, s.slot_code, s.floor_id, f.floor_number, f.floor_name, s.slot_number, "
                + "s.slot_type, s.status, v.registration_number AS current_reg, t.ticket_id AS current_ticket "
                + "FROM parking_slots s "
                + "JOIN parking_floors f ON f.floor_id = s.floor_id "
                + "LEFT JOIN parking_tickets t ON t.slot_id = s.slot_id AND t.ticket_status = 'ACTIVE' "
                + "LEFT JOIN vehicles v ON v.vehicle_id = t.vehicle_id "
                + "ORDER BY f.floor_number, s.slot_number";
        Map<Integer, ParkingFloor> floors = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int floorId = rs.getInt("floor_id");
                ParkingFloor floor = floors.get(floorId);
                if (floor == null) {
                    floor = new ParkingFloor(floorId, rs.getInt("floor_number"), rs.getString("floor_name"));
                    floors.put(floorId, floor);
                }
                long ticket = rs.getLong("current_ticket");
                Long ticketId = rs.wasNull() ? null : ticket;
                floor.addSlot(new ParkingSlot(
                        rs.getInt("slot_id"), rs.getString("slot_code"), floorId, rs.getInt("floor_number"),
                        rs.getString("floor_name"), rs.getInt("slot_number"),
                        SlotType.valueOf(rs.getString("slot_type")), SlotStatus.valueOf(rs.getString("status")),
                        rs.getString("current_reg"), ticketId));
            }
        }
        return new ArrayList<>(floors.values());
    }

    static ParkingSlot map(ResultSet rs) throws SQLException {
        return new ParkingSlot(
                rs.getInt("slot_id"), rs.getString("slot_code"), rs.getInt("floor_id"),
                rs.getInt("floor_number"), rs.getString("floor_name"), rs.getInt("slot_number"),
                SlotType.valueOf(rs.getString("slot_type")), SlotStatus.valueOf(rs.getString("status")));
    }
}
