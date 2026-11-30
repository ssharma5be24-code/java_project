package com.parksmart.repository;

import com.parksmart.enums.PaymentMethodType;
import com.parksmart.model.Payment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC access to {@code payments}. The UNIQUE key on {@code ticket_id} means a second
 * insert for the same ticket fails with {@link java.sql.SQLIntegrityConstraintViolationException},
 * so a ticket can never be paid twice - even if the application had a bug.
 */
public class PaymentRepository implements Repository<Payment, Long> {

    private static final String SELECT = "SELECT payment_id, ticket_id, amount, payment_method, payment_reference, "
            + "payment_time, payment_status FROM payments ";

    public Payment insert(Connection conn, Payment payment) throws SQLException {
        String sql = "INSERT INTO payments (ticket_id, amount, payment_method, payment_reference, payment_time, payment_status) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, payment.getTicketId());
            ps.setBigDecimal(2, payment.getAmount());
            ps.setString(3, payment.getMethod().name());
            ps.setString(4, payment.getReference());
            ps.setObject(5, payment.getPaymentTime());
            ps.setString(6, payment.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new Payment(keys.getLong(1), payment.getTicketId(), payment.getAmount(), payment.getMethod(),
                        payment.getReference(), payment.getPaymentTime(), payment.getStatus());
            }
        }
    }

    @Override
    public Optional<Payment> findById(Connection conn, Long id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT + "WHERE payment_id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Payment> findByTicketId(Connection conn, long ticketId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT + "WHERE ticket_id = ?")) {
            ps.setLong(1, ticketId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Payment> findAll(Connection conn) throws SQLException {
        List<Payment> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SELECT + "ORDER BY payment_time DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    private static Payment map(ResultSet rs) throws SQLException {
        return new Payment(
                rs.getLong("payment_id"),
                rs.getLong("ticket_id"),
                rs.getBigDecimal("amount"),
                PaymentMethodType.valueOf(rs.getString("payment_method")),
                rs.getString("payment_reference"),
                rs.getObject("payment_time", LocalDateTime.class),
                rs.getString("payment_status"));
    }
}
