package vn.bluemoon.model;

import java.math.BigDecimal;

// >>> [S2-T20][S2-T23][S2-T24][S2-T27] bắt đầu: số dư đóng phí của MỘT khoản thu cho MỘT hộ (phải đóng, đã nộp, còn lại, trạng thái); khoản tự nguyện không có phải đóng / còn lại / trạng thái
/**
 * [S2-T20] Tình trạng đóng phí của một khoản thu cho một hộ, MỘT kiểu dữ liệu dùng cho mọi màn hình, kết quả ghi nhận thanh toán và truy vấn
 * nợ / chưa đóng (S2-T27) để số liệu không thể lệch nhau.
 * <ul>
 * <li>Khoản BẮT BUỘC ({@link #mandatory}): {@code amountDue} lấy từ khoản phải thu, {@code paid} là tổng thanh toán còn hiệu lực,
 * {@code remaining} = phải đóng trừ đã nộp, {@code status} tính bằng {@link CollectionStatus#of}. {@code receivableId} khác null.</li>
 * <li>[S2-T26][S2-T27] Khoản TỰ NGUYỆN ({@link #voluntary}): {@code paid} là tổng đã đóng góp; {@code receivableId}, {@code amountDue},
 * {@code remaining}, {@code status} đều là null (AC-US21-01: không có số tiền bắt buộc và số tiền còn thiếu). Không bao giờ là nợ
 * ({@link #isOutstanding()} luôn false).</li>
 * </ul>
 */
public record FeeBalance(long householdId, String apartmentNumber, String ownerName, long feeId, String feeName, String period,
                         boolean voluntary, Long receivableId, BigDecimal amountDue, BigDecimal paid, BigDecimal remaining,
                         CollectionStatus status, int paymentCount) {

    /** Khoản bắt buộc: tính còn lại và trạng thái từ phải đóng và đã nộp. */
    public static FeeBalance mandatory(long householdId, String apartmentNumber, String ownerName, long feeId, String feeName,
                                       String period, long receivableId, BigDecimal amountDue, BigDecimal paid, int paymentCount) {
        return new FeeBalance(householdId, apartmentNumber, ownerName, feeId, feeName, period, false, receivableId, amountDue, paid,
                CollectionStatus.remaining(amountDue, paid), CollectionStatus.of(amountDue, paid), paymentCount);
    }

    /** [S2-T26] Khoản tự nguyện: chỉ có tổng đã đóng góp, không có phải đóng / còn lại / trạng thái. */
    public static FeeBalance voluntary(long householdId, String apartmentNumber, String ownerName, long feeId, String feeName,
                                       String period, BigDecimal paid, int paymentCount) {
        return new FeeBalance(householdId, apartmentNumber, ownerName, feeId, feeName, period, true, null, null, paid, null, null,
                paymentCount);
    }

    /** [S2-T27] Còn nợ (còn phải đóng một khoản bắt buộc) hay không. Khoản tự nguyện luôn false. */
    public boolean isOutstanding() {
        return !voluntary && remaining != null && remaining.signum() > 0;
    }
}
// <<< [S2-T20][S2-T23][S2-T24][S2-T27] kết thúc
