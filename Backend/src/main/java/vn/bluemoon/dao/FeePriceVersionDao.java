package vn.bluemoon.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import vn.bluemoon.model.FeePriceVersion;

// >>> [S2-T05] bắt đầu: truy cập bảng fee_price_versions (chỉ thêm, tra đơn giá tại một thời điểm, lịch sử)
/**
 * [S2-T05] Truy cập bảng fee_price_versions. Chỉ có thêm và đọc: không có hàm sửa dòng cũ. Hàm {@link #deleteByFee} chỉ để
 * xóa khoản thu chưa được sử dụng. Khối khác (khoản phải thu) dùng {@link #priceAt} trong giao dịch của mình để lấy đơn giá
 * rồi SAO CHÉP vào bản ghi của mình.
 */
public final class FeePriceVersionDao {

    private static final String COLUMNS = "id, fee_id, unit_price, effective_from, created_by";

    public long insert(Connection c, long feeId, BigDecimal unitPrice, LocalDateTime effectiveFrom, String createdBy)
            throws SQLException {
        String sql = "INSERT INTO fee_price_versions (fee_id, unit_price, effective_from, created_by) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, feeId);
            ps.setBigDecimal(2, unitPrice);
            ps.setTimestamp(3, Timestamp.valueOf(effectiveFrom));
            ps.setString(4, createdBy);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    /** Phiên bản có hiệu lực tại thời điểm {@code at}: effective_from <= at mới nhất; cùng thời điểm thì id lớn hơn. */
    public Optional<FeePriceVersion> priceAt(Connection c, long feeId, LocalDateTime at) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM fee_price_versions WHERE fee_id = ? AND effective_from <= ?"
                + " ORDER BY effective_from DESC, id DESC LIMIT 1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, feeId);
            ps.setTimestamp(2, Timestamp.valueOf(at));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Phiên bản mới nhất bất kể thời điểm (để effective_from không bị lùi khi đồng hồ máy bị chỉnh ngược). */
    public Optional<FeePriceVersion> latest(Connection c, long feeId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM fee_price_versions WHERE fee_id = ?"
                + " ORDER BY effective_from DESC, id DESC LIMIT 1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, feeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Phiên bản được LƯU SAU CÙNG (id lớn nhất), không phụ thuộc đồng hồ nào: chính là đơn giá mà cột {@code fees.unit_price} và màn hình
     * Khoản thu đang hiển thị (mỗi lần đổi giá ghi cột đó và thêm một phiên bản trong cùng giao dịch). Dùng khi sinh khoản phải thu (F2).
     */
    public Optional<FeePriceVersion> lastSaved(Connection c, long feeId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM fee_price_versions WHERE fee_id = ? ORDER BY id DESC LIMIT 1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, feeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Toàn bộ lịch sử đơn giá của một khoản thu, cũ nhất trước. */
    public List<FeePriceVersion> history(Connection c, long feeId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM fee_price_versions WHERE fee_id = ? ORDER BY effective_from, id";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, feeId);
            try (ResultSet rs = ps.executeQuery()) {
                List<FeePriceVersion> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(map(rs));
                }
                return result;
            }
        }
    }

    /** Chỉ dùng khi xóa khoản thu chưa được sử dụng. */
    public void deleteByFee(Connection c, long feeId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM fee_price_versions WHERE fee_id = ?")) {
            ps.setLong(1, feeId);
            ps.executeUpdate();
        }
    }

    private static FeePriceVersion map(ResultSet rs) throws SQLException {
        return new FeePriceVersion(rs.getLong("id"), rs.getLong("fee_id"), rs.getBigDecimal("unit_price"),
                rs.getTimestamp("effective_from").toLocalDateTime(), rs.getString("created_by"));
    }
}
// <<< [S2-T05] kết thúc
