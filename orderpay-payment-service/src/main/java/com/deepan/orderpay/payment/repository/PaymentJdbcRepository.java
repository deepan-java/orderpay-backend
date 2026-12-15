package com.deepan.orderpay.payment.repository;

import com.deepan.orderpay.payment.dto.PaymentResponse;
import com.deepan.orderpay.payment.dto.PaymentStatusCountResponse;
import com.deepan.orderpay.payment.entity.PaymentMethod;
import com.deepan.orderpay.payment.entity.PaymentStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public class PaymentJdbcRepository {
    private final JdbcTemplate jdbcTemplate;
    public PaymentJdbcRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<PaymentResponse> findPaymentsByOrderId(
            Long orderId, int page, int size) {

        String sql = """
            SELECT id, order_id, amount, payment_method,
                   status, created_at
            FROM payments
            WHERE order_id = ?
            ORDER BY created_at DESC
            LIMIT ? OFFSET ?
            """;

        int offset = page * size;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            PaymentResponse response = new PaymentResponse();

            response.setPaymentId(rs.getLong("id"));
            response.setOrderId(rs.getLong("order_id"));
            response.setAmount(rs.getBigDecimal("amount"));
            response.setPaymentMethod(
                    PaymentMethod.valueOf(rs.getString("payment_method"))
            );
            response.setStatus(
                    PaymentStatus.valueOf(rs.getString("status"))
            );
            response.setCreatedAt(
                    rs.getTimestamp("created_at").toLocalDateTime()
            );

            return response;
        }, orderId, size, offset);
    }

    public BigDecimal getTotalSuccessfulPaymentAmount() {
        String sql = """
            SELECT COALESCE(SUM(amount), 0)
            FROM payments
            WHERE status = 'SUCCESS'
            """;
        return jdbcTemplate.queryForObject(sql, BigDecimal.class);
    }

    public PaymentStatusCountResponse getPaymentStatusCounts() {

        String sql = """
            SELECT status, COUNT(*) AS payment_count
            FROM payments
            GROUP BY status
            """;

        return jdbcTemplate.query(sql, rs -> {
            long successfulPayments = 0;
            long failedPayments = 0;
            while (rs.next()) {
                String status = rs.getString("status");
                long count = rs.getLong("payment_count");

                if ("SUCCESS".equals(status)) {
                    successfulPayments = count;
                } else if ("FAILED".equals(status)) {
                    failedPayments = count;
                }
            }
            return new PaymentStatusCountResponse(
                    successfulPayments,
                    failedPayments
            );
        });
    }
}
