package vn.bluemoon.service;

import java.math.BigDecimal;

/**
 * [S3-T12] Bộ số liệu thu phí (US-32), dùng chung cho một khoản thu, một tháng và tổng cộng.
 * <ul>
 * <li>{@code totalDue}, {@code mandatoryCollected}, {@code totalRemaining}, các số đếm khoản phải thu: chỉ khoản thu BẮT BUỘC (mỗi khoản phải thu là một hộ
 * trong một khoản thu và kỳ). {@code totalRemaining} cộng số còn lại của từng khoản phải thu, không bao giờ âm.</li>
 * <li>{@code voluntaryCollected}: số tiền đóng góp tự nguyện còn hiệu lực; {@code contributionCount}: số lượt (hộ, đợt) có đóng góp. Khoản tự nguyện không có phải thu
 * hay còn lại.</li>
 * </ul>
 * Số đã thu = {@link #totalCollected()} = tổng mọi thanh toán còn hiệu lực (thanh toán đã hủy không tính, thanh toán đã sửa tính theo giá trị hiện hành).
 */
public record CollectionFigures(BigDecimal totalDue, BigDecimal mandatoryCollected, BigDecimal voluntaryCollected, BigDecimal totalRemaining,
                                int receivableCount, int paidCount, int partialCount, int unpaidCount, int contributionCount) {

    // >>> [S3-T12] bắt đầu: số liệu bằng 0, tổng đã thu, số khoản chưa đóng đủ và phép cộng hai bộ số liệu
    private static final BigDecimal ZERO_MONEY = BigDecimal.ZERO.setScale(2);

    /** Mọi giá trị bằng 0 (kỳ / khoản thu chưa có dữ liệu, AC-US32-03). */
    public static final CollectionFigures ZERO = new CollectionFigures(ZERO_MONEY, ZERO_MONEY, ZERO_MONEY, ZERO_MONEY, 0, 0, 0, 0, 0);

    /** Tổng số đã thu = thanh toán bắt buộc + đóng góp tự nguyện còn hiệu lực. */
    public BigDecimal totalCollected() {
        return mandatoryCollected.add(voluntaryCollected);
    }

    /** Số khoản phải thu còn nợ: đóng một phần cộng chưa đóng (cùng quy tắc với danh sách hộ chưa đóng, còn lại lớn hơn 0). */
    public int owingCount() {
        return partialCount + unpaidCount;
    }

    public CollectionFigures plus(CollectionFigures other) {
        return new CollectionFigures(totalDue.add(other.totalDue), mandatoryCollected.add(other.mandatoryCollected),
                voluntaryCollected.add(other.voluntaryCollected), totalRemaining.add(other.totalRemaining),
                receivableCount + other.receivableCount, paidCount + other.paidCount, partialCount + other.partialCount,
                unpaidCount + other.unpaidCount, contributionCount + other.contributionCount);
    }
    // <<< [S3-T12] kết thúc
}
