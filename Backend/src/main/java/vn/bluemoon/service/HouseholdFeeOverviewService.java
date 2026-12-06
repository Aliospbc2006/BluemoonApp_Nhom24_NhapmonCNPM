package vn.bluemoon.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.bluemoon.dao.HouseholdDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentRevision;
import vn.bluemoon.model.PaymentRevisionType;

/**
 * Xem khoản thu và lịch sử thanh toán của MỘT hộ (US-29).
 * [S3-T05] {@link #overview}: trạng thái từng khoản thu (Đã đóng / Đóng một phần / Chưa đóng) và {@link #paymentHistory}: lịch sử thanh toán
 * (cả đã hủy, đánh dấu rõ). Tái sử dụng {@link PaymentService#balancesOfHousehold}, {@link PaymentService#history} và
 * {@link PaymentService#revisions}: không viết lại quy tắc tính nợ nên số liệu trùng với mọi màn hình khác.
 * Quyền: HOUSEHOLD_VIEW (xem hộ) và FEE_VIEW (xem khoản thu / thanh toán), kiểm tra ở tầng service (xem docs/Ma_Tran_Vai_Tro_S3.md).
 */
public final class HouseholdFeeOverviewService {

    // >>> [S3-T05] bắt đầu: thành phần phụ thuộc; tổng quan khoản thu của hộ (dựa trên PaymentService.balancesOfHousehold), thanh toán đã hủy không tính là đã đóng
    private final Database db;
    private final HouseholdDao households;
    private final PaymentService payments;
    private final SessionContext context;

    public HouseholdFeeOverviewService(Database db, HouseholdDao households, PaymentService payments, SessionContext context) {
        this.db = db;
        this.households = households;
        this.payments = payments;
        this.context = context;
    }

    /**
     * AC-US29-01: mỗi khoản thu và kỳ của hộ kèm số tiền phải đóng, đã nộp, còn lại và trạng thái. Khoản BẮT BUỘC đã có khoản phải thu (nhiều kỳ
     * được liệt kê riêng) rồi khoản TỰ NGUYỆN (chỉ có số đã đóng góp, nhãn {@link HouseholdFeeLine#VOLUNTARY_LABEL}). Khoản bắt buộc mà hộ chưa
     * có khoản phải thu (chưa sinh) không có dòng. AC-US29-03: chỉ thanh toán còn hiệu lực được cộng vào số đã nộp; thanh toán đã hủy được đếm
     * riêng ({@link HouseholdFeeLine#cancelledCount}). Hộ không tồn tại: {@link NotFoundException}.
     */
    public HouseholdFeeOverview overview(long householdId) {
        context.require(Permission.HOUSEHOLD_VIEW);
        context.require(Permission.FEE_VIEW);
        Household household = requireHousehold(householdId);
        List<FeeBalance> balances = new ArrayList<>(payments.balancesOfHousehold(householdId));
        List<Payment> cancelled = payments.history(householdId, null).stream().filter(p -> !p.isActive()).toList();
        // Khoản tự nguyện chỉ còn thanh toán đã hủy (và đã ngừng áp dụng) không có dòng số dư: thêm dòng 0 để việc hủy vẫn được thấy.
        for (Payment p : cancelled) {
            if (p.receivableId() == null && balances.stream().noneMatch(b -> b.voluntary() && b.feeId() == p.feeId())) {
                balances.add(FeeBalance.voluntary(household.id(), household.apartmentNumber(), household.ownerName(), p.feeId(),
                        p.feeName(), p.period(), BigDecimal.ZERO.setScale(2), 0));
            }
        }
        List<HouseholdFeeLine> lines = new ArrayList<>(balances.size());
        BigDecimal due = BigDecimal.ZERO.setScale(2);
        BigDecimal paid = BigDecimal.ZERO.setScale(2);
        BigDecimal remaining = BigDecimal.ZERO.setScale(2);
        BigDecimal voluntary = BigDecimal.ZERO.setScale(2);
        for (FeeBalance b : balances) {
            List<Payment> own = cancelled.stream().filter(p -> belongsTo(p, b)).toList();
            BigDecimal cancelledAmount = own.stream().map(Payment::amount).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
            lines.add(new HouseholdFeeLine(b, own.size(), cancelledAmount));
            if (b.voluntary()) {
                voluntary = voluntary.add(b.paid());
            } else {
                due = due.add(b.amountDue());
                paid = paid.add(b.paid());
                remaining = remaining.add(b.remaining());
            }
        }
        return new HouseholdFeeOverview(household, List.copyOf(lines), due, paid, remaining, voluntary);
    }

    /** Thanh toán thuộc dòng số dư: khoản bắt buộc so theo khoản phải thu; khoản tự nguyện (không có khoản phải thu) so theo khoản thu. */
    private static boolean belongsTo(Payment p, FeeBalance b) {
        return b.voluntary() ? p.receivableId() == null && p.feeId() == b.feeId() : b.receivableId().equals(p.receivableId());
    }

    private Household requireHousehold(long householdId) {
        return db.read(c -> households.findById(c, householdId))
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hộ gia đình."));
    }

    /** Thông báo khi hộ chưa có khoản thu nào (giao diện hiển thị thay cho bảng trống). */
    public static String noFeeMessage(String apartmentNumber) {
        return "Hộ " + apartmentNumber + " chưa có khoản thu nào.";
    }
    // <<< [S3-T05] kết thúc

    // >>> [S3-T05] bắt đầu: lịch sử thanh toán của một hộ, thanh toán đã hủy được đánh dấu và có lý do hủy
    /**
     * AC-US29-02, AC-US29-03: lịch sử thanh toán của hộ (ngày nộp, số tiền, người thu), mới nhất trước, GỒM cả thanh toán đã hủy; mỗi dòng cho biết
     * đã hủy hay còn hiệu lực ({@link HouseholdPaymentRow#cancelled}), lý do hủy và số lần sửa. Hộ chưa có thanh toán: danh sách rỗng
     * (giao diện hiển thị {@link #noPaymentMessage}). Hộ không tồn tại: {@link NotFoundException}.
     */
    public List<HouseholdPaymentRow> paymentHistory(long householdId) {
        context.require(Permission.HOUSEHOLD_VIEW);
        context.require(Permission.FEE_VIEW);
        requireHousehold(householdId);
        Map<Long, List<PaymentRevision>> revisionsByPayment = new HashMap<>();
        for (PaymentRevision r : payments.revisions(householdId, null)) {
            revisionsByPayment.computeIfAbsent(r.paymentId(), k -> new ArrayList<>()).add(r);
        }
        List<HouseholdPaymentRow> rows = new ArrayList<>();
        for (Payment p : payments.history(householdId, null)) {
            List<PaymentRevision> own = revisionsByPayment.getOrDefault(p.id(), List.of());
            PaymentRevision cancellation = own.stream().filter(r -> r.type() == PaymentRevisionType.CANCEL).reduce((a, b) -> b).orElse(null);
            int edits = (int) own.stream().filter(r -> r.type() == PaymentRevisionType.EDIT).count();
            rows.add(new HouseholdPaymentRow(p, cancellation, edits));
        }
        return rows;
    }

    /** Thông báo khi hộ chưa có thanh toán nào (không nêu số căn hộ vì danh sách rỗng không mang thông tin hộ). */
    public static String noPaymentMessage() {
        return "Hộ này chưa có thanh toán nào.";
    }
    // <<< [S3-T05] kết thúc
}
