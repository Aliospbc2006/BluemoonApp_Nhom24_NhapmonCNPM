package vn.bluemoon.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeType;

/**
 * Danh sách hộ chưa đóng (US-31).
 * [S3-T09] {@link #list}: các hộ còn số tiền lớn hơn 0 cho một khoản thu BẮT BUỘC và kỳ đã chọn (mỗi khoản thu đã gắn với một kỳ), loại khoản tự nguyện.
 * Không tự tính nợ: gọi {@link PaymentService#outstandingDues} (nguồn nợ dùng chung), nên số liệu trùng màn hình Thanh toán, tổng nợ ở Tìm kiếm hộ và Thống kê.
 * Quyền: HOUSEHOLD_VIEW và FEE_VIEW, kiểm tra ở tầng service (xem docs/Ma_Tran_Vai_Tro_S3.md).
 */
public final class UnpaidHouseholdService {

    // >>> [S3-T09] bắt đầu: hộ chưa đóng của một khoản thu bắt buộc và kỳ (AC-US31-01..03): dựa trên PaymentService.outstandingDues, loại khoản tự nguyện
    private final FeeService fees;
    private final PaymentService payments;
    private final SessionContext context;

    public UnpaidHouseholdService(FeeService fees, PaymentService payments, SessionContext context) {
        this.fees = fees;
        this.payments = payments;
        this.context = context;
    }

    /** Hộ xếp theo số căn hộ tự nhiên (như màn hình Tìm kiếm), bằng nhau thì theo mã hộ. */
    private static final Comparator<UnpaidHouseholdRow> BY_APARTMENT = (a, b) -> {
        int order = HouseholdSearchService.naturalCompare(a.apartmentNumber(), b.apartmentNumber());
        return order != 0 ? order : Long.compare(a.householdId(), b.householdId());
    };

    /**
     * AC-US31-01: mọi hộ có số tiền còn lại lớn hơn 0 (chưa đóng hoặc đóng một phần) của khoản thu {@code feeId} (khoản thu đã gắn với một kỳ), kèm số tiền
     * phải đóng, đã nộp và còn lại. AC-US31-02: hộ đã đóng đủ không có trong danh sách. AC-US31-03: khoản thu TỰ NGUYỆN luôn cho danh sách rỗng
     * (không phải nợ). Danh sách rỗng đi kèm {@link UnpaidHouseholdList#emptyMessage}. Khoản thu không tồn tại: {@link NotFoundException}.
     */
    public UnpaidHouseholdList list(long feeId) {
        context.require(Permission.HOUSEHOLD_VIEW);
        context.require(Permission.FEE_VIEW);
        Fee fee = fees.get(feeId);
        BigDecimal none = BigDecimal.ZERO.setScale(2);
        if (fee.type() == FeeType.VOLUNTARY) {
            return new UnpaidHouseholdList(fee, List.of(), none, voluntaryMessage(fee));
        }
        List<UnpaidHouseholdRow> rows = payments.outstandingDues(feeId).stream()
                .map(UnpaidHouseholdRow::new).sorted(BY_APARTMENT).toList();
        BigDecimal total = rows.stream().map(UnpaidHouseholdRow::remaining).reduce(none, BigDecimal::add);
        String message = null;
        if (rows.isEmpty()) {
            message = payments.balancesOfFee(feeId).isEmpty() ? noReceivableMessage(fee) : allPaidMessage(fee);
        }
        return new UnpaidHouseholdList(fee, rows, total, message);
    }

    /** Thông báo cho khoản thu tự nguyện (AC-US31-03): không phải nợ nên không có hộ chưa đóng. */
    public static String voluntaryMessage(Fee fee) {
        return "Khoản thu \"" + fee.name() + "\" (" + fee.period() + ") là khoản tự nguyện nên không có hộ nào được tính là chưa đóng.";
    }

    /** Thông báo khi chưa sinh khoản phải thu cho khoản thu bắt buộc (không biết hộ nào phải đóng). */
    public static String noReceivableMessage(Fee fee) {
        return "Chưa có khoản phải thu nào cho khoản thu \"" + fee.name() + "\" kỳ " + fee.period()
                + ". Hãy sinh khoản phải thu ở màn hình Khoản phải thu trước.";
    }

    /** Thông báo khi mọi hộ đã đóng đủ (AC-US31-02). */
    public static String allPaidMessage(Fee fee) {
        return "Mọi hộ đã đóng đủ khoản thu \"" + fee.name() + "\" kỳ " + fee.period() + ".";
    }
    // <<< [S3-T09] kết thúc
}
