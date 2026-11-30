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

import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.model.PaymentRecordStatus;

// >>> [S2-T17][S2-T19][S2-T20][S2-T23][S2-T26][S2-T27] bắt đầu: truy cập bảng payments: thêm, tra, liệt kê; khóa khoản phải thu; tổng đã nộp; số dư đóng phí (bắt buộc) và đóng góp (tự nguyện)
/**
 * [S2-T17] Truy cập bảng payments. Mọi hàm nhận Connection để service gộp nhiều thao tác vào một giao dịch. Kiểm tra quyền và quy tắc nghiệp vụ
 * nằm ở PaymentService.
 *
 * <p>QUY ƯỚC CHO KHỐI D (sửa / hủy thanh toán): mọi phép tính tổng chỉ cộng các dòng có {@code payment_status = 'ACTIVE'} (hằng {@link #ACTIVE});
 * hủy một thanh toán chỉ cần đổi cột đó rồi gọi lại {@link #balanceOfReceivable}. Không có hàm sửa / xóa ở đây: khối D đã thêm hàm của mình ở PaymentRevisionDao
 * và PHẢI khóa dòng khoản phải thu bằng {@link #lockReceivable} trước khi đọc tổng rồi ghi, như {@code PaymentService.record}.
 */
public final class PaymentDao {

    /** Giá trị cột payment_status của thanh toán còn hiệu lực; mọi phép tổng đều lọc theo đây. */
    static final String ACTIVE = "'ACTIVE'";

    private static final String SELECT = "SELECT p.id, p.household_id, h.apartment_number, h.owner_name, p.fee_id, f.fee_name,"
            + " p.receivable_id, p.period_label, p.amount, p.paid_on, p.payment_method, p.payment_status, p.recorded_by, p.recorded_at"
            + " FROM payments p JOIN households h ON h.id = p.household_id JOIN fees f ON f.id = p.fee_id";
    private static final String ORDER = " ORDER BY p.paid_on DESC, p.id DESC";

    /** Thêm một thanh toán còn hiệu lực. {@code receivableId} null với khoản tự nguyện. @return mã mới */
    public long insert(Connection c, long householdId, long feeId, Long receivableId, String periodLabel, BigDecimal amount,
                       LocalDate paidOn, PaymentMethod method, String recordedBy, LocalDateTime recordedAt) throws SQLException {
        String sql = "INSERT INTO payments (household_id, fee_id, receivable_id, period_label, amount, paid_on, payment_method,"
                + " payment_status, recorded_by, recorded_at) VALUES (?, ?, ?, ?, ?, ?, ?, " + ACTIVE + ", ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, householdId);
            ps.setLong(2, feeId);
            if (receivableId == null) {
                ps.setNull(3, Types.BIGINT);
            } else {
                ps.setLong(3, receivableId);
            }
            ps.setString(4, periodLabel);
            ps.setBigDecimal(5, amount);
            ps.setDate(6, java.sql.Date.valueOf(paidOn));
            ps.setString(7, method.name());
            ps.setString(8, recordedBy);
            ps.setTimestamp(9, Timestamp.valueOf(recordedAt));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public Optional<Payment> findById(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT + " WHERE p.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Các thanh toán (cả đã hủy, mới nhất trước) lọc theo hộ và/hoặc khoản thu; null = không lọc. Đã hủy vẫn được liệt kê để lịch sử đầy đủ
     * (khối D); phép tính tổng KHÔNG dùng hàm này.
     */
    public List<Payment> list(Connection c, Long householdId, Long feeId) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT);
        List<Long> params = new ArrayList<>();
        String glue = " WHERE ";
        if (householdId != null) {
            sql.append(glue).append("p.household_id = ?");
            params.add(householdId);
            glue = " AND ";
        }
        if (feeId != null) {
            sql.append(glue).append("p.fee_id = ?");
            params.add(feeId);
        }
        sql.append(ORDER);
        try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setLong(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Payment> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        }
    }

    /**
     * [S2-T19] Khóa dòng khoản phải thu cho tới hết giao dịch ({@code SELECT ... FOR UPDATE}, một bảng, không join) để hai thanh toán cho cùng
     * khoản phải thu không chạy chồng nhau và không cùng vượt số tiền phải đóng. PHẢI gọi trước khi đọc {@link #sumActive}.
     * @return số tiền phải đóng, hoặc rỗng nếu không có khoản phải thu
     */
    public Optional<BigDecimal> lockReceivable(Connection c, long receivableId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT amount_due FROM receivables WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, receivableId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getBigDecimal(1)) : Optional.empty();
            }
        }
    }

    /** [S2-T23] Tổng các thanh toán CÒN HIỆU LỰC của một khoản phải thu (0 nếu chưa có). */
    public BigDecimal sumActive(Connection c, long receivableId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE receivable_id = ? AND payment_status = " + ACTIVE)) {
            ps.setLong(1, receivableId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1).setScale(2);
            }
        }
    }

    /** [S2-T20][S2-T23] Số dư đóng phí của một khoản phải thu (rỗng nếu không có hoặc không phải khoản bắt buộc). */
    public Optional<FeeBalance> balanceOfReceivable(Connection c, long receivableId) throws SQLException {
        List<FeeBalance> list = mandatoryBalances(c, null, null, receivableId);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    /**
     * [S2-T20][S2-T23] Số dư của các khoản phải thu BẮT BUỘC, lọc theo khoản thu / hộ / mã khoản phải thu (null = không lọc), theo số căn hộ.
     * Chỉ tính thanh toán còn hiệu lực. Đây là nguồn duy nhất của trạng thái đóng phí (xem {@link FeeBalance}).
     */
    public List<FeeBalance> mandatoryBalances(Connection c, Long feeId, Long householdId, Long receivableId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT r.id AS receivable_id, r.household_id, h.apartment_number, h.owner_name, r.fee_id,"
                + " f.fee_name, r.period_label, r.amount_due,"
                + " (SELECT COALESCE(SUM(p.amount), 0) FROM payments p WHERE p.receivable_id = r.id AND p.payment_status = " + ACTIVE + ") AS paid,"
                + " (SELECT COUNT(*) FROM payments p2 WHERE p2.receivable_id = r.id AND p2.payment_status = " + ACTIVE + ") AS cnt"
                + " FROM receivables r JOIN households h ON h.id = r.household_id JOIN fees f ON f.id = r.fee_id"
                + " WHERE f.fee_type = 'MANDATORY'");
        List<Long> params = new ArrayList<>();
        if (feeId != null) {
            sql.append(" AND r.fee_id = ?");
            params.add(feeId);
        }
        if (householdId != null) {
            sql.append(" AND r.household_id = ?");
            params.add(householdId);
        }
        if (receivableId != null) {
            sql.append(" AND r.id = ?");
            params.add(receivableId);
        }
        sql.append(" ORDER BY h.apartment_number, r.id");
        try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setLong(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<FeeBalance> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(FeeBalance.mandatory(rs.getLong("household_id"), rs.getString("apartment_number"),
                            rs.getString("owner_name"), rs.getLong("fee_id"), rs.getString("fee_name"), rs.getString("period_label"),
                            rs.getLong("receivable_id"), rs.getBigDecimal("amount_due"), rs.getBigDecimal("paid").setScale(2),
                            rs.getInt("cnt")));
                }
                return result;
            }
        }
    }

    /**
     * [S2-T27] Truy vấn DÙNG CHUNG cho nợ / chưa đóng (Sprint 3 thống kê gọi hàm này): chỉ các khoản phải thu của khoản thu BẮT BUỘC mà
     * còn phải đóng ({@code remaining > 0}). Khoản thu tự nguyện không bao giờ xuất hiện: bảng khoản phải thu không có dòng của chúng và
     * truy vấn còn lọc {@code fee_type = 'MANDATORY'} để chắc chắn dù sau này có ai chèn nhầm. Hộ chưa đóng góp cho đợt tự nguyện
     * KHÔNG xuất hiện và không có khoản nợ nào (AC-US21-02).
     */
    public List<FeeBalance> outstanding(Connection c, Long feeId, Long householdId) throws SQLException {
        List<FeeBalance> result = new ArrayList<>();
        for (FeeBalance balance : mandatoryBalances(c, feeId, householdId, null)) {
            if (balance.isOutstanding()) {
                result.add(balance);
            }
        }
        return result;
    }

    /**
     * [S2-T26] Số tiền đóng góp (còn hiệu lực) cho các khoản thu TỰ NGUYỆN, gộp theo (hộ, khoản thu), lọc theo khoản thu / hộ (null = không lọc).
     * Chỉ hộ ĐÃ đóng góp mới có dòng. Không có số phải đóng, còn lại hay trạng thái (không phải nợ).
     */
    public List<FeeBalance> voluntaryContributions(Connection c, Long feeId, Long householdId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT p.household_id, h.apartment_number, h.owner_name, p.fee_id, f.fee_name,"
                + " p.period_label, SUM(p.amount) AS total, COUNT(*) AS cnt"
                + " FROM payments p JOIN households h ON h.id = p.household_id JOIN fees f ON f.id = p.fee_id"
                + " WHERE f.fee_type = 'VOLUNTARY' AND p.payment_status = " + ACTIVE);
        List<Long> params = new ArrayList<>();
        if (feeId != null) {
            sql.append(" AND p.fee_id = ?");
            params.add(feeId);
        }
        if (householdId != null) {
            sql.append(" AND p.household_id = ?");
            params.add(householdId);
        }
        sql.append(" GROUP BY p.household_id, h.apartment_number, h.owner_name, p.fee_id, f.fee_name, p.period_label"
                + " ORDER BY h.apartment_number, p.fee_id");
        try (PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setLong(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<FeeBalance> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(FeeBalance.voluntary(rs.getLong("household_id"), rs.getString("apartment_number"),
                            rs.getString("owner_name"), rs.getLong("fee_id"), rs.getString("fee_name"), rs.getString("period_label"),
                            rs.getBigDecimal("total").setScale(2), rs.getInt("cnt")));
                }
                return result;
            }
        }
    }

    private static Payment map(ResultSet rs) throws SQLException {
        long receivable = rs.getLong("receivable_id");
        Long receivableId = rs.wasNull() ? null : receivable;
        return new Payment(rs.getLong("id"), rs.getLong("household_id"), rs.getString("apartment_number"),
                rs.getString("owner_name"), rs.getLong("fee_id"), rs.getString("fee_name"), receivableId,
                rs.getString("period_label"), rs.getBigDecimal("amount"), rs.getDate("paid_on").toLocalDate(),
                PaymentMethod.valueOf(rs.getString("payment_method")), PaymentRecordStatus.valueOf(rs.getString("payment_status")),
                rs.getString("recorded_by"), rs.getTimestamp("recorded_at").toLocalDateTime());
    }
}
// <<< [S2-T17][S2-T19][S2-T20][S2-T23][S2-T26][S2-T27] kết thúc
