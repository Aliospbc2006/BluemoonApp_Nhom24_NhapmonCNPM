package vn.bluemoon.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.model.PaymentRevision;
import vn.bluemoon.model.PaymentRevisionType;

// >>> [S2-T30][S2-T32] bắt đầu: truy cập lịch sử sửa / hủy thanh toán và các câu lệnh ghi lên bảng payments (sửa chi tiết, đánh dấu đã hủy, khóa dòng)
/**
 * [S2-T30] Truy cập bảng {@code payment_revisions} và các câu UPDATE của khối D lên bảng {@code payments}. Nằm ở lớp riêng (không thêm vào
 * {@link PaymentDao}) để không đụng mã khối C. Mọi hàm nhận Connection để service gộp vào MỘT giao dịch. KHÔNG có hàm xóa: dòng thanh toán
 * gốc và lịch sử luôn được giữ (AC-US26-01).
 *
 * <p>[S2-T32] QUY ĐỊNH KHÓA: trước khi gọi các hàm ghi ở đây, service PHẢI khóa khoản phải thu bằng {@link PaymentDao#lockReceivable} (nếu có)
 * rồi khóa dòng thanh toán bằng {@link #lockPayment}, sau đó mới đọc tổng và ghi.
 */
public final class PaymentRevisionDao {

    private static final String SELECT = "SELECT r.id, r.payment_id, r.revision_type, r.reason, r.old_amount, r.old_paid_on, r.old_method,"
            + " r.new_amount, r.new_paid_on, r.new_method, r.changed_by, r.changed_at"
            + " FROM payment_revisions r JOIN payments p ON p.id = r.payment_id";

    /** Khóa dòng thanh toán tới hết giao dịch ({@code SELECT ... FOR UPDATE}) để hai người không cùng sửa / hủy một thanh toán. */
    public void lockPayment(Connection c, long paymentId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM payments WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, paymentId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
            }
        }
    }

    /** Sửa số tiền, ngày nộp, hình thức của thanh toán CÒN HIỆU LỰC. @return số dòng đã đổi (0 nếu thanh toán không còn hiệu lực) */
    public int updateDetails(Connection c, long paymentId, BigDecimal amount, LocalDate paidOn, PaymentMethod method) throws SQLException {
        String sql = "UPDATE payments SET amount = ?, paid_on = ?, payment_method = ? WHERE id = ? AND payment_status = " + PaymentDao.ACTIVE;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBigDecimal(1, amount);
            ps.setDate(2, java.sql.Date.valueOf(paidOn));
            ps.setString(3, method.name());
            ps.setLong(4, paymentId);
            return ps.executeUpdate();
        }
    }

    /** Đánh dấu thanh toán CÒN HIỆU LỰC là Đã hủy (không xóa dòng). @return số dòng đã đổi (0 nếu đã hủy rồi) */
    public int markCancelled(Connection c, long paymentId) throws SQLException {
        String sql = "UPDATE payments SET payment_status = 'CANCELLED' WHERE id = ? AND payment_status = " + PaymentDao.ACTIVE;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, paymentId);
            return ps.executeUpdate();
        }
    }

    /** Thêm một dòng lịch sử. {@code newAmount}, {@code newPaidOn}, {@code newMethod} là null với dòng hủy. @return mã mới */
    public long insert(Connection c, long paymentId, PaymentRevisionType type, String reason, BigDecimal oldAmount, LocalDate oldPaidOn,
                       PaymentMethod oldMethod, BigDecimal newAmount, LocalDate newPaidOn, PaymentMethod newMethod, String changedBy,
                       LocalDateTime changedAt) throws SQLException {
        String sql = "INSERT INTO payment_revisions (payment_id, revision_type, reason, old_amount, old_paid_on, old_method,"
                + " new_amount, new_paid_on, new_method, changed_by, changed_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, paymentId);
            ps.setString(2, type.name());
            ps.setString(3, reason);
            ps.setBigDecimal(4, oldAmount);
            ps.setDate(5, java.sql.Date.valueOf(oldPaidOn));
            ps.setString(6, oldMethod.name());
            if (newAmount == null) {
                ps.setNull(7, Types.DECIMAL);
            } else {
                ps.setBigDecimal(7, newAmount);
            }
            if (newPaidOn == null) {
                ps.setNull(8, Types.DATE);
            } else {
                ps.setDate(8, java.sql.Date.valueOf(newPaidOn));
            }
            if (newMethod == null) {
                ps.setNull(9, Types.VARCHAR);
            } else {
                ps.setString(9, newMethod.name());
            }
            ps.setString(10, changedBy);
            ps.setTimestamp(11, Timestamp.valueOf(changedAt));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public Optional<PaymentRevision> findById(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE r.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Lịch sử sửa / hủy (cũ nhất trước) lọc theo thanh toán, hộ và/hoặc khoản thu; null = không lọc. */
    public List<PaymentRevision> list(Connection c, Long paymentId, Long householdId, Long feeId) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT);
        List<Long> params = new ArrayList<>();
        String glue = " WHERE ";
        if (paymentId != null) {
            sql.append(glue).append("r.payment_id = ?");
            params.add(paymentId);
            glue = " AND ";
        }
        if (householdId != null) {
            sql.append(glue).append("p.household_id = ?");
            params.add(householdId);
            glue = " AND ";
        }
        if (feeId != null) {
            sql.append(glue).append("p.fee_id = ?");
            params.add(feeId);
        }
        sql.append(" ORDER BY r.id");
        try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setLong(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<PaymentRevision> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        }
    }

    private static PaymentRevision map(ResultSet rs) throws SQLException {
        BigDecimal newAmount = rs.getBigDecimal("new_amount");
        java.sql.Date newPaidOn = rs.getDate("new_paid_on");
        String newMethod = rs.getString("new_method");
        return new PaymentRevision(rs.getLong("id"), rs.getLong("payment_id"), PaymentRevisionType.valueOf(rs.getString("revision_type")),
                rs.getString("reason"), rs.getBigDecimal("old_amount"), rs.getDate("old_paid_on").toLocalDate(),
                PaymentMethod.valueOf(rs.getString("old_method")), newAmount, newPaidOn == null ? null : newPaidOn.toLocalDate(),
                newMethod == null ? null : PaymentMethod.valueOf(newMethod), rs.getString("changed_by"),
                rs.getTimestamp("changed_at").toLocalDateTime());
    }
}
// <<< [S2-T30][S2-T32] kết thúc
