package com.parksmart.repository;

import com.parksmart.enums.VehicleType;
import com.parksmart.model.Vehicle;
import com.parksmart.model.VehicleFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC access to the {@code vehicles} table. */
public class VehicleRepository implements Repository<Vehicle, Long> {

    private static final String COLUMNS = "vehicle_id, registration_number, vehicle_type, customer_name, created_at";

    @Override
    public Optional<Vehicle> findById(Connection conn, Long id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM vehicles WHERE vehicle_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Vehicle> findAll(Connection conn) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM vehicles ORDER BY registration_number";
        List<Vehicle> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    /**
     * @param forUpdate true to lock the row ({@code SELECT ... FOR UPDATE}) until the
     *                  transaction ends, so two requests for the same vehicle are serialised
     */
    public Optional<Vehicle> findByRegistration(Connection conn, String registration, boolean forUpdate)
            throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM vehicles WHERE registration_number = ?"
                + (forUpdate ? " FOR UPDATE" : "");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, registration);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Inserts the vehicle and returns a copy carrying the generated id. */
    public Vehicle insert(Connection conn, Vehicle vehicle, LocalDateTime createdAt) throws SQLException {
        String sql = "INSERT INTO vehicles (registration_number, vehicle_type, customer_name, created_at) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, vehicle.getRegistrationNumber());
            ps.setString(2, vehicle.getType().name());
            ps.setString(3, vehicle.getCustomerName());
            ps.setObject(4, createdAt);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                long id = keys.getLong(1);
                return VehicleFactory.create(vehicle.getType(), id, vehicle.getRegistrationNumber(),
                        vehicle.getCustomerName(), createdAt);
            }
        }
    }

    public void updateCustomerName(Connection conn, long vehicleId, String customerName) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE vehicles SET customer_name = ? WHERE vehicle_id = ?")) {
            ps.setString(1, customerName);
            ps.setLong(2, vehicleId);
            ps.executeUpdate();
        }
    }

    static Vehicle map(ResultSet rs) throws SQLException {
        return VehicleFactory.create(
                VehicleType.valueOf(rs.getString("vehicle_type")),
                rs.getLong("vehicle_id"),
                rs.getString("registration_number"),
                rs.getString("customer_name"),
                rs.getObject("created_at", LocalDateTime.class));
    }
}
