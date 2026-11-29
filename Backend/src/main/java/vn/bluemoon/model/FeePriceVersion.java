package vn.bluemoon.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// >>> [S2-T05] bắt đầu: một phiên bản đơn giá có hiệu lực từ một thời điểm (bảng fee_price_versions)
/** [S2-T05] Đơn giá của một khoản thu có hiệu lực từ {@code effectiveFrom} cho tới khi có phiên bản mới hơn. */
public record FeePriceVersion(long id, long feeId, BigDecimal unitPrice, LocalDateTime effectiveFrom, String createdBy) {
}
// <<< [S2-T05] kết thúc
