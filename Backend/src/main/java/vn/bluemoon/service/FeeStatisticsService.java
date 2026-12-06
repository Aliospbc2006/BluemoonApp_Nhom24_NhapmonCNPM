package vn.bluemoon.service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import vn.bluemoon.dao.PaymentDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;

/**
 * Thống kê thu phí (US-32).
 * [S3-T12] Tổng phải thu, đã thu, còn lại và số hộ đã đóng / đóng một phần / chưa đóng theo từng khoản thu (đã gắn với một kỳ) và theo tháng của kỳ.
 * Nguồn số liệu là số dư của {@link PaymentDao#mandatoryBalances} / {@link PaymentDao#voluntaryContributions}: chỉ cộng thanh toán CÒN HIỆU LỰC,
 * thanh toán đã hủy không bao giờ được tính, thanh toán đã sửa tính theo số tiền hiện hành (cùng quy tắc với {@link PaymentService}).
 * Quyền: REPORT_VIEW (Quản trị và Thủ quỹ, ĐỀ XUẤT chờ PO) và FEE_VIEW, kiểm tra ở tầng service (xem docs/Ma_Tran_Vai_Tro_S3.md).
 */
public final class FeeStatisticsService {

    // >>> [S3-T12] bắt đầu: thành phần phụ thuộc, kiểm tra quyền, đọc số liệu của mọi khoản thu bằng hai truy vấn tổng hợp (không truy vấn theo từng hộ)
    private static final Pattern MONTH_PERIOD = Pattern.compile("\\s*(\\d{1,2})\\s*/\\s*(\\d{4})\\s*");

    private final Database db;
    private final PaymentDao payments;
    private final FeeService fees;
    private final SessionContext context;

    public FeeStatisticsService(Database db, PaymentDao payments, FeeService fees, SessionContext context) {
        this.db = db;
        this.payments = payments;
        this.fees = fees;
        this.context = context;
    }

    private void requireAccess() {
        context.require(Permission.REPORT_VIEW);
        context.require(Permission.FEE_VIEW);
    }

    /**
     * Tháng của kỳ khi kỳ có dạng "M/yyyy" hoặc "MM/yyyy" với tháng từ 1 đến 12 ("11/2026"); null với kỳ khác (ví dụ "Đợt Tết 2027", "Quý 4/2026").
     * Mốc tháng là KỲ của khoản thu chứ không phải ngày nộp tiền (xem docs/Luu_Y_Cho_PO_S3.md).
     */
    public static YearMonth monthOf(String period) {
        if (period == null) {
            return null;
        }
        Matcher m = MONTH_PERIOD.matcher(period);
        if (!m.matches()) {
            return null;
        }
        int month = Integer.parseInt(m.group(1));
        return month >= 1 && month <= 12 ? YearMonth.of(Integer.parseInt(m.group(2)), month) : null;
    }

    /** Chụp số liệu của mọi khoản thu (kể cả khoản thu đã ngừng áp dụng và khoản chưa có khoản phải thu: số liệu bằng 0). */
    private List<FeeCollectionStat> snapshot() {
        List<Fee> all = fees.list(null, null);
        Map<Long, List<FeeBalance>> byFee = new HashMap<>();
        db.read(c -> {
            for (FeeBalance b : payments.mandatoryBalances(c, null, null, null)) {
                byFee.computeIfAbsent(b.feeId(), k -> new ArrayList<>()).add(b);
            }
            for (FeeBalance b : payments.voluntaryContributions(c, null, null)) {
                byFee.computeIfAbsent(b.feeId(), k -> new ArrayList<>()).add(b);
            }
            return null;
        });
        List<FeeCollectionStat> stats = new ArrayList<>(all.size());
        for (Fee fee : all) {
            stats.add(new FeeCollectionStat(fee, figuresOf(fee, byFee.getOrDefault(fee.id(), List.of()))));
        }
        stats.sort(BY_PERIOD_THEN_NAME);
        return stats;
    }

    /** Tháng mới nhất trước, kỳ không theo tháng sau cùng; cùng tháng thì theo tên khoản thu rồi theo mã. */
    private static final Comparator<FeeCollectionStat> BY_PERIOD_THEN_NAME = Comparator
            .comparing(FeeCollectionStat::month, Comparator.nullsLast(Comparator.<YearMonth>reverseOrder()))
            .thenComparing(s -> s.fee().name().toLowerCase(Locale.ROOT))
            .thenComparingLong(s -> s.fee().id());

    private static CollectionFigures figuresOf(Fee fee, List<FeeBalance> balances) {
        BigDecimal due = BigDecimal.ZERO.setScale(2);
        BigDecimal mandatoryPaid = BigDecimal.ZERO.setScale(2);
        BigDecimal voluntaryPaid = BigDecimal.ZERO.setScale(2);
        BigDecimal remaining = BigDecimal.ZERO.setScale(2);
        int paid = 0;
        int partial = 0;
        int unpaid = 0;
        int contributions = 0;
        for (FeeBalance b : balances) {
            if (b.voluntary()) {
                voluntaryPaid = voluntaryPaid.add(b.paid());
                contributions++;
                continue;
            }
            due = due.add(b.amountDue());
            mandatoryPaid = mandatoryPaid.add(b.paid());
            remaining = remaining.add(b.remaining());
            if (b.status() == CollectionStatus.PAID) {
                paid++;
            } else if (b.status() == CollectionStatus.PARTIAL) {
                partial++;
            } else {
                unpaid++;
            }
        }
        int receivables = paid + partial + unpaid;
        return new CollectionFigures(due, mandatoryPaid, voluntaryPaid, remaining, receivables, paid, partial, unpaid, contributions);
    }
    // <<< [S3-T12] kết thúc

    // >>> [S3-T12] bắt đầu: thống kê theo khoản thu và kỳ, và tổng cộng (AC-US32-01, AC-US32-03)
    /**
     * AC-US32-01: thống kê của TỪNG khoản thu (mỗi khoản thu đã gắn với một kỳ), kỳ mới nhất trước. Khoản bắt buộc: tổng phải thu, đã thu, còn lại, số hộ đã đóng /
     * đóng một phần / chưa đóng. Khoản tự nguyện: chỉ số đã thu. Khoản thu chưa có dữ liệu cho số liệu bằng 0 (AC-US32-03). Chưa có khoản thu nào: danh sách rỗng.
     */
    public List<FeeCollectionStat> byFee() {
        requireAccess();
        return snapshot();
    }

    /** Thống kê của MỘT khoản thu; khoản thu không tồn tại: {@link NotFoundException}; chưa có dữ liệu: số liệu bằng 0, không báo lỗi (AC-US32-03). */
    public FeeCollectionStat forFee(long feeId) {
        requireAccess();
        Fee fee = fees.get(feeId);
        return snapshot().stream().filter(s -> s.fee().id() == feeId).findFirst()
                .orElseGet(() -> new FeeCollectionStat(fee, CollectionFigures.ZERO));
    }

    /** Tổng cộng của mọi khoản thu: tổng phải thu, đã thu (gồm đóng góp tự nguyện), còn lại, số hộ theo trạng thái. Chưa có dữ liệu: mọi giá trị 0. */
    public CollectionFigures total() {
        requireAccess();
        return totalOf(snapshot());
    }

    /**
     * Rà soát S3-T41 (O-7): tổng cộng TÍNH TỪ một danh sách đã chụp (ví dụ kết quả {@link #byFee}). Màn hình Thống kê gọi {@code byFee()} MỘT lần rồi tính bảng theo tháng và dòng
     * tổng từ chính danh sách đó ({@link #monthsOf}, hàm này), thay vì gọi ba hàm công khai (ba lần chụp riêng): thanh toán ghi giữa các lần gọi không làm bảng và dòng tổng lệch nhau.
     * Hàm thuần, không đọc cơ sở dữ liệu nên không cần quyền.
     */
    public static CollectionFigures totalOf(List<FeeCollectionStat> stats) {
        return sum(stats);
    }

    private static CollectionFigures sum(List<FeeCollectionStat> stats) {
        CollectionFigures total = CollectionFigures.ZERO;
        for (FeeCollectionStat s : stats) {
            total = total.plus(s.figures());
        }
        return total;
    }
    // <<< [S3-T12] kết thúc

    // >>> [S3-T12] bắt đầu: thống kê theo tháng của kỳ (cộng các khoản thu cùng tháng), nhóm "Kỳ khác" cho kỳ không theo tháng (AC-US32-01, AC-US32-03)
    /**
     * Thống kê THEO THÁNG: cộng các khoản thu có kỳ thuộc cùng tháng (kỳ dạng "MM/yyyy"); tháng mới nhất trước, nhóm "Kỳ khác" (kỳ không có dạng tháng) cuối cùng
     * nếu có. Chỉ các tháng có ít nhất một khoản thu. Tháng có khoản thu mà chưa có thanh toán: số đã thu 0.
     */
    public List<MonthCollectionStat> byMonth() {
        requireAccess();
        return monthsOf(snapshot());
    }

    /** Rà soát S3-T41 (O-7): nhóm theo tháng TỪ một danh sách đã chụp (như {@link #byMonth} nhưng không chụp lại số liệu); hàm thuần, không cần quyền. */
    public static List<MonthCollectionStat> monthsOf(List<FeeCollectionStat> stats) {
        Map<YearMonth, List<FeeCollectionStat>> grouped = new TreeMap<>(Comparator.nullsLast(Comparator.<YearMonth>reverseOrder()));
        for (FeeCollectionStat s : stats) {
            grouped.computeIfAbsent(s.month(), k -> new ArrayList<>()).add(s);
        }
        List<MonthCollectionStat> result = new ArrayList<>(grouped.size());
        grouped.forEach((month, list) -> result.add(new MonthCollectionStat(month, list.size(), sum(list))));
        return result;
    }

    /** Thống kê của MỘT tháng; tháng chưa có khoản thu nào: số liệu bằng 0, không báo lỗi (AC-US32-03). */
    public MonthCollectionStat forMonth(YearMonth month) {
        requireAccess();
        List<FeeCollectionStat> inMonth = snapshot().stream().filter(s -> month.equals(s.month())).toList();
        return new MonthCollectionStat(month, inMonth.size(), sum(inMonth));
    }
    // <<< [S3-T12] kết thúc
}
