package vn.bluemoon.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * [S3-T03] Truy vấn tổng hợp cho màn hình tìm hộ: tổng số tiền còn nợ của MỌI hộ trong MỘT câu SQL (không truy vấn từng hộ).
 */
public final class HouseholdSearchDao {

    // >>> [S3-T03] bắt đầu: tổng nợ theo hộ, cùng quy tắc nợ với PaymentDao.outstanding
    /**
     * Tổng số tiền còn nợ theo mã hộ. CÙNG QUY TẮC với {@code PaymentDao.mandatoryBalances / outstanding}: chỉ khoản thu BẮT BUỘC có khoản
     * phải thu; mỗi khoản còn lại = phải đóng trừ tổng thanh toán còn hiệu lực ({@code payment_status = 'ACTIVE'}), không bao giờ âm; chỉ cộng
     * khoản còn lại lớn hơn 0. Khoản tự nguyện không bao giờ là nợ. Hộ không nợ không có trong kết quả (người gọi coi là 0). SQL chỉ dùng
     * cú pháp chung của MySQL 8 và H2.
     */
    public Map<Long, BigDecimal> totalOutstandingByHousehold(Connection c) throws SQLException {
        String sql = "SELECT t.household_id, SUM(t.remaining) AS total FROM ("
                + " SELECT r.household_id, CASE WHEN r.amount_due - COALESCE(p.paid, 0) > 0 THEN r.amount_due - COALESCE(p.paid, 0)"
                + " ELSE 0 END AS remaining"
                + " FROM receivables r JOIN fees f ON f.id = r.fee_id"
                + " LEFT JOIN (SELECT receivable_id, SUM(amount) AS paid FROM payments WHERE payment_status = " + PaymentDao.ACTIVE
                + " AND receivable_id IS NOT NULL GROUP BY receivable_id) p ON p.receivable_id = r.id"
                + " WHERE f.fee_type = 'MANDATORY') t GROUP BY t.household_id";
        Map<Long, BigDecimal> totals = new HashMap<>();
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                totals.put(rs.getLong("household_id"), rs.getBigDecimal("total").setScale(2, RoundingMode.HALF_UP));
            }
        }
        return totals;
    }
    // <<< [S3-T03] kết thúc
}
