package vn.bluemoon.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import vn.bluemoon.dao.PaymentDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.model.Payment;

/**
 * Thống kê đợt đóng góp tự nguyện (US-33).
 * [S3-T16] {@link #periods}: tổng số tiền và số hộ đóng góp của từng đợt; {@link #forFee}: tổng số tiền và danh sách các hộ đã đóng góp (hộ, số tiền, ngày) của MỘT đợt.
 * Chỉ cộng thanh toán CÒN HIỆU LỰC (thanh toán đã hủy không tính, thanh toán đã sửa tính theo số tiền hiện hành, cùng quy tắc với {@link PaymentService} và
 * {@link FeeStatisticsService}). Hộ chưa đóng góp không có trong danh sách và không bao giờ bị coi là còn nợ (AC-US33-02).
 * Quyền: REPORT_VIEW (Quản trị và Thủ quỹ, ĐỀ XUẤT chờ PO) và FEE_VIEW, kiểm tra ở tầng service (xem docs/Ma_Tran_Vai_Tro_S3.md).
 */
public final class ContributionStatisticsService {

    // >>> [S3-T16] bắt đầu: thành phần phụ thuộc và kiểm tra quyền
    private final Database db;
    private final PaymentDao payments;
    private final FeeService fees;
    private final SessionContext context;

    public ContributionStatisticsService(Database db, PaymentDao payments, FeeService fees, SessionContext context) {
        this.db = db;
        this.payments = payments;
        this.fees = fees;
        this.context = context;
    }

    private void requireAccess() {
        context.require(Permission.REPORT_VIEW);
        context.require(Permission.FEE_VIEW);
    }
    // <<< [S3-T16] kết thúc

    // >>> [S3-T16] bắt đầu: danh sách các đợt tự nguyện kèm tổng đã đóng góp, bằng MỘT truy vấn tổng hợp cho mọi đợt (không truy vấn riêng từng đợt)
    /**
     * Mọi đợt đóng góp tự nguyện (kể cả đợt đã ngừng áp dụng và đợt chưa có ai đóng góp, số liệu bằng 0), đợt có hạn gần nhất trước (thứ tự của {@link FeeService#list}).
     * Chưa có đợt tự nguyện nào: danh sách rỗng.
     */
    public List<ContributionSummary> periods() {
        requireAccess();
        List<Fee> voluntary = fees.list(FeeType.VOLUNTARY, null);
        Map<Long, List<FeeBalance>> byFee = new HashMap<>();
        db.read(c -> {
            for (FeeBalance b : payments.voluntaryContributions(c, null, null)) {
                byFee.computeIfAbsent(b.feeId(), k -> new ArrayList<>()).add(b);
            }
            return null;
        });
        List<ContributionSummary> result = new ArrayList<>(voluntary.size());
        for (Fee fee : voluntary) {
            List<FeeBalance> balances = byFee.getOrDefault(fee.id(), List.of());
            BigDecimal total = BigDecimal.ZERO.setScale(2);
            int count = 0;
            for (FeeBalance b : balances) {
                total = total.add(b.paid());
                count += b.paymentCount();
            }
            result.add(new ContributionSummary(fee, total, balances.size(), count));
        }
        return result;
    }
    // <<< [S3-T16] kết thúc

    // >>> [S3-T16] bắt đầu: tổng số tiền và danh sách các hộ đã đóng góp của MỘT đợt (AC-US33-01, AC-US33-02)
    /** Hộ xếp theo số căn hộ tự nhiên (như màn hình Tìm kiếm), bằng nhau thì theo mã hộ. */
    private static final Comparator<ContributionRow> BY_APARTMENT = (a, b) -> {
        int order = HouseholdSearchService.naturalCompare(a.apartmentNumber(), b.apartmentNumber());
        return order != 0 ? order : Long.compare(a.householdId(), b.householdId());
    };

    /**
     * AC-US33-01: tổng số tiền đã đóng góp và danh sách các hộ đã đóng góp cho đợt {@code feeId} (khoản thu TỰ NGUYỆN đã gắn với một kỳ), mỗi hộ một dòng với tổng số tiền,
     * số lần, ngày đóng góp đầu tiên và gần nhất. AC-US33-02: hộ chưa đóng góp không có trong danh sách và không bị đánh dấu còn nợ. Đợt chưa có đóng góp: danh sách rỗng, tổng 0,
     * kèm {@link ContributionReport#emptyMessage}. Khoản thu không tồn tại: {@link NotFoundException}; khoản thu BẮT BUỘC: {@link ValidationException} (đó là việc của thống
     * kê thu phí, không phải đóng góp).
     */
    public ContributionReport forFee(long feeId) {
        requireAccess();
        Fee fee = fees.get(feeId);
        if (fee.type() != FeeType.VOLUNTARY) {
            throw new ValidationException(Map.of("fee", notVoluntaryMessage(fee)));
        }
        List<Payment> all = db.read(c -> payments.list(c, null, feeId));
        Map<Long, List<Payment>> byHousehold = new LinkedHashMap<>();
        for (Payment p : all) {
            if (p.isActive()) {
                byHousehold.computeIfAbsent(p.householdId(), k -> new ArrayList<>()).add(p);
            }
        }
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        List<ContributionRow> rows = new ArrayList<>(byHousehold.size());
        for (List<Payment> list : byHousehold.values()) {
            BigDecimal sum = BigDecimal.ZERO.setScale(2);
            LocalDate first = null;
            LocalDate last = null;
            for (Payment p : list) {
                sum = sum.add(p.amount());
                first = first == null || p.paidOn().isBefore(first) ? p.paidOn() : first;
                last = last == null || p.paidOn().isAfter(last) ? p.paidOn() : last;
            }
            Payment any = list.get(0);
            rows.add(new ContributionRow(any.householdId(), any.apartmentNumber(), any.ownerName(), sum, list.size(), first, last));
            total = total.add(sum);
        }
        rows.sort(BY_APARTMENT);
        return new ContributionReport(fee, total, rows, rows.isEmpty() ? noContributionMessage(fee) : null);
    }

    /** Thông báo khi đợt chưa có khoản đóng góp nào (không phải lỗi, không hộ nào bị coi là còn nợ). */
    public static String noContributionMessage(Fee fee) {
        return "Đợt đóng góp \"" + fee.name() + "\" (" + fee.period() + ") chưa có khoản đóng góp nào. Đóng góp tự nguyện không phải là khoản nợ.";
    }

    /** Thông báo khi chọn nhầm khoản thu bắt buộc. */
    public static String notVoluntaryMessage(Fee fee) {
        return "Khoản thu \"" + fee.name() + "\" (" + fee.period() + ") là khoản bắt buộc. Thống kê đóng góp chỉ dành cho đợt tự nguyện; "
                + "hãy xem số liệu khoản bắt buộc ở màn hình Thống kê.";
    }
    // <<< [S3-T16] kết thúc
}
