package com.parksmart.repository;

import com.parksmart.enums.VehicleType;
import com.parksmart.model.ParkingRate;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** JDBC access to {@code parking_rates} (hourly tariff per vehicle type). */
public class ParkingRateRepository implements Repository<ParkingRate, VehicleType> {

    @Override
    public Optional<ParkingRate> findById(Connection conn, VehicleType type) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT vehicle_type, hourly_rate, updated_at FROM parking_rates WHERE vehicle_type = ?")) {
            ps.setString(1, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<ParkingRate> findAll(Connection conn) throws SQLException {
        List<ParkingRate> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT vehicle_type, hourly_rate, updated_at FROM parking_rates ORDER BY hourly_rate");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    /**
     * All rates keyed by vehicle type. EnumMap: compact array-backed map with O(1)
     * access and iteration in enum order (BIKE, CAR, TRUCK).
     */
    public Map<VehicleType, BigDecimal> findAllAsMap(Connection conn) throws SQLException {
        Map<VehicleType, BigDecimal> rates = new EnumMap<>(VehicleType.class);
        for (ParkingRate r : findAll(conn)) {
            rates.put(r.getVehicleType(), r.getHourlyRate());
        }
        return rates;
    }

    private static ParkingRate map(ResultSet rs) throws SQLException {
        return new ParkingRate(VehicleType.valueOf(rs.getString("vehicle_type")),
                rs.getBigDecimal("hourly_rate"), rs.getObject("updated_at", LocalDateTime.class));
    }
}
