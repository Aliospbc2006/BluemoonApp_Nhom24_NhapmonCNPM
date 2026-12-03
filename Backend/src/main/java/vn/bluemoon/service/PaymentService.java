package vn.bluemoon.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import vn.bluemoon.dao.HouseholdDao;
import vn.bluemoon.dao.PaymentDao;
import vn.bluemoon.dao.ReceivableDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.CollectionStatus;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeBalance;
import vn.bluemoon.model.FeeStatus;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.Payment;
import vn.bluemoon.model.PaymentMethod;
import vn.bluemoon.model.Receivable;
import vn.bluemoon.model.StatusRecalculationRule;

/**
 * Nghiệp vụ thanh toán (US-21, US-22, US-23).
 * [S2-T19] {@link #record}: kiểm tra hộ, khoản thu, số tiền, ngày, hình thức và lưu MỘT thanh toán trong một giao dịch, có khóa dòng khoản phải thu.
 * [S2-T20][S2-T23] Số dư và trạng thái đóng phí (Chưa đóng / Đóng một phần / Đã đóng) tính từ tổng các thanh toán còn hiệu lực; nhiều thanh toán cho một khoản phải thu.
 * [S2-T26] Khoản thu tự nguyện: thanh toán tham chiếu trực tiếp (hộ, khoản thu), không qua khoản phải thu, số tiền dương bất kỳ, không phải nợ.
 * [S2-T27] {@link #outstandingDues}: truy vấn nợ / chưa đóng chung, loại khoản tự nguyện.
 *
 * <p>Quyền (dùng quyền có sẵn, xem docs/Ma_Tran_Vai_Tro_S2.md): ghi nhận cần PAYMENT_RECORD (Thủ quỹ và Quản trị); xem số dư, lịch sử, nợ
 * cần FEE_VIEW. Các hàm có {@link Connection} (dành cho khối D, Sprint 3) KHÔNG kiểm tra quyền, service gọi tự kiểm tra.
 */
public final class PaymentService {

    // >>> [S2-T17][S2-T19] bắt đầu: thành phần phụ thuộc, SessionContext kiểm tra quyền và đồng hồ
    private final Database db;
    private final PaymentDao payments;
    private final ReceivableDao receivables;
    private final HouseholdDao households;
    private final FeeService fees;
    private final SessionContext context;
    private final Clock clock;

    public PaymentService(Database db, PaymentDao payments, ReceivableDao receivables, HouseholdDao households, FeeService fees,
                          SessionContext context, Clock clock) {
        this.db = db;
        this.payments = payments;
        this.receivables = receivables;
        this.households = households;
        this.fees = fees;
        this.context = context;
        this.clock = clock;
    }
    // <<< [S2-T17][S2-T19] kết thúc

    // >>> [S2-T19][S2-T26] bắt đầu: ghi nhận thanh toán: kiểm tra form (lỗi theo từng trường, không lưu gì khi có lỗi), rẽ nhánh bắt buộc / tự nguyện trong MỘT giao dịch
    /**
     * [S2-T19] AC-US22: ghi nhận một thanh toán.
     * <ul>
     * <li>Chưa chọn hộ / khoản thu, số tiền không phải số dương (hoặc không phải đồng nguyên), thiếu hoặc sai ngày (hoặc ngày ở tương lai),
     * thiếu hình thức: {@link ValidationException} theo từng trường, KHÔNG lưu gì (AC-US22-03).</li>
     * <li>Khoản thu phải đang áp dụng ({@link FeeService#requireActive}, AC-US17-03).</li>
     * <li>Khoản BẮT BUỘC: hộ phải có khoản phải thu; số tiền không được vượt số còn lại ([S2-T23] AC-US23-03).</li>
     * <li>[S2-T26] Khoản TỰ NGUYỆN: số tiền dương bất kỳ, không so sánh với số phải đóng (AC-US21-03).</li>
     * </ul>
     * Mọi thứ nằm trong một giao dịch; người ghi nhận là tài khoản đang đăng nhập.
     */
    public RecordedPayment record(PaymentForm form) {
        Session session = context.require(Permission.PAYMENT_RECORD);
        Errors errors = new Errors();
        if (form.householdId() == null) {
            errors.add("household", "Chưa chọn hộ gia đình.");
        }
        if (form.feeId() == null) {
            errors.add("fee", "Chưa chọn khoản thu.");
        }
        BigDecimal amount = parseAmount(form.amountText(), errors);
        LocalDate paidOn = InputParsers.requireDate(form.paidOnText(), "paidOn", "Ngày nộp", errors);
        if (paidOn != null && paidOn.isAfter(LocalDate.now(clock))) {
            errors.add("paidOn", "Ngày nộp không được ở tương lai.");
        }
        if (form.method() == null) {
            errors.add("method", "Hình thức thanh toán là bắt buộc.");
        }
        errors.throwIfAny();

        // READ COMMITTED (Database.inWriteTransaction): để sumActive sau khi khóa đọc được thanh toán người đến trước vừa commit (xem Ghi_Chu_Ma_S2.md mục 13, F1)
        return db.inWriteTransaction(c -> {
            Household household = households.findById(c, form.householdId()).orElseThrow(
                    () -> new ValidationException(Map.of("household", "Hộ gia đình đã chọn không tồn tại.")));
            Fee fee = fees.requireActive(c, form.feeId());
            LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
            if (fee.type() == FeeType.VOLUNTARY) {
                return recordVoluntary(c, session, household, fee, amount, paidOn, form.method(), now);
            }
            return recordMandatory(c, session, household, fee, amount, paidOn, form.method(), now);
        });
    }

    /** Số tiền dương, đồng nguyên (VND không có đơn vị nhỏ hơn đồng; ĐỀ XUẤT, xem Luu_Y_Cho_PO_S2.md mục C). */
    private static BigDecimal parseAmount(String text, Errors errors) {
        if (text == null || text.isBlank()) {
            errors.add("amount", "Số tiền là bắt buộc.");
            return null;
        }
        BigDecimal amount = Money.parsePositive(text, "amount", "Số tiền", errors);
        if (amount != null && amount.stripTrailingZeros().scale() > 0) {
            errors.add("amount", "Số tiền phải là số đồng nguyên (không có phần lẻ dưới 1 đồng).");
            return null;
        }
        return amount;
    }
    // <<< [S2-T19][S2-T26] kết thúc

    // >>> [S2-T19][S2-T23] bắt đầu: ghi thanh toán cho khoản BẮT BUỘC: khóa khoản phải thu, cộng các thanh toán đã có, từ chối nộp vượt số còn lại
    private RecordedPayment recordMandatory(Connection c, Session session, Household household, Fee fee, BigDecimal amount,
                                            LocalDate paidOn, PaymentMethod method, LocalDateTime now) throws SQLException {
        Receivable receivable = receivables.findByHouseholdAndFee(c, household.id(), fee.id()).orElseThrow(
                () -> new ValidationException(Map.of("fee", "Hộ " + household.apartmentNumber() + " chưa có khoản phải thu cho khoản thu \""
                        + fee.name() + "\" kỳ " + fee.period() + ". Hãy sinh khoản phải thu trước khi ghi nhận thanh toán.")));
        // Khóa dòng khoản phải thu RỒI MỚI đọc tổng đã nộp: hai thanh toán cùng lúc cho một khoản phải thu phải chạy lần lượt,
        // người đến sau thấy tổng đã gồm thanh toán của người trước nên không thể cùng vượt số tiền phải đóng.
        BigDecimal due = payments.lockReceivable(c, receivable.id()).orElseThrow(
                () -> new NotFoundException("Không tìm thấy khoản phải thu."));
        BigDecimal paid = payments.sumActive(c, receivable.id());
        BigDecimal remaining = CollectionStatus.remaining(due, paid);
        if (remaining.signum() == 0) {
            throw new ValidationException(Map.of("amount", "Khoản thu \"" + fee.name() + "\" của hộ " + household.apartmentNumber()
                    + " đã đóng đủ " + Money.format(due) + ", không nhận thêm thanh toán."));
        }
        if (amount.compareTo(remaining) > 0) {
            throw new ValidationException(Map.of("amount", "Số tiền " + Money.format(amount) + " lớn hơn số tiền còn lại "
                    + Money.format(remaining) + " (phải đóng " + Money.format(due) + ", đã nộp " + Money.format(paid)
                    + "). Hãy nhập tối đa " + Money.format(remaining) + "."));
        }
        long id = payments.insert(c, household.id(), fee.id(), receivable.id(), fee.period(), amount, paidOn, method,
                session.username(), now);
        FeeBalance after = payments.balanceOfReceivable(c, receivable.id()).orElseThrow();
        return new RecordedPayment(payments.findById(c, id).orElseThrow(), after);
    }
    // <<< [S2-T19][S2-T23] kết thúc

    // >>> [S2-T26] bắt đầu: ghi thanh toán cho khoản TỰ NGUYỆN: tham chiếu trực tiếp (hộ, khoản thu), không có khoản phải thu, số tiền dương bất kỳ, không so sánh với số phải đóng
    /**
     * [S2-T26] AC-US21-03. LỰA CHỌN THIẾT KẾ: khoản tự nguyện KHÔNG có khoản phải thu (khối B từ chối sinh) nên thanh toán lưu với
     * {@code receivable_id = NULL}, tham chiếu trực tiếp (hộ, khoản thu) qua {@code household_id} và {@code fee_id}. Không khóa gì,
     * không kiểm tra số tiền tối đa nào ngoài trần chung của {@link Money}. Một hộ đóng góp nhiều lần cho cùng một đợt được.
     */
    private RecordedPayment recordVoluntary(Connection c, Session session, Household household, Fee fee, BigDecimal amount,
                                            LocalDate paidOn, PaymentMethod method, LocalDateTime now) throws SQLException {
        long id = payments.insert(c, household.id(), fee.id(), null, fee.period(), amount, paidOn, method, session.username(), now);
        FeeBalance after = payments.voluntaryContributions(c, fee.id(), household.id()).get(0);
        return new RecordedPayment(payments.findById(c, id).orElseThrow(), after);
    }
    // <<< [S2-T26] kết thúc

    // >>> [S2-T18][S2-T19] bắt đầu: gợi ý điền sẵn form ghi nhận thanh toán (ngày hôm nay, tiền mặt, số còn lại) để thủ quỹ chỉ phải chọn hộ và khoản thu
    /**
     * [S2-T18] Gợi ý form cho (hộ, khoản thu) đã chọn: ngày nộp = hôm nay, hình thức = tiền mặt, số tiền = số tiền CÒN LẠI của khoản bắt buộc
     * (để trống với khoản tự nguyện hoặc khi không còn gì phải đóng). Giao diện điền sẵn từ đây nên trường hợp phổ biến "đóng đủ" chỉ cần
     * chọn hộ, chọn khoản thu rồi xác nhận (xem Luu_Y_Cho_PO_S2.md mục C, đếm bước THEO THIẾT KẾ, chưa đo thật).
     */
    public PaymentForm suggestForm(long householdId, long feeId) {
        context.require(Permission.PAYMENT_RECORD);
        String amountText = balanceOf(householdId, feeId)
                .filter(b -> !b.voluntary() && b.remaining().signum() > 0)
                .map(b -> Money.formatNumber(b.remaining()))
                .orElse("");
        return new PaymentForm(householdId, feeId, amountText, InputParsers.format(LocalDate.now(clock)), PaymentMethod.CASH);
    }
    // <<< [S2-T18][S2-T19] kết thúc

    // >>> [S2-T20][S2-T23][S2-T24] bắt đầu: xem số dư và trạng thái đóng phí (Chưa đóng / Đóng một phần / Đã đóng) của khoản thu cho một hộ, theo hộ, theo khoản thu; lịch sử thanh toán
    /**
     * [S2-T20] Số dư của MỘT khoản thu cho MỘT hộ. Khoản bắt buộc: rỗng nếu hộ chưa có khoản phải thu. Khoản tự nguyện: tổng đã đóng góp
     * (0 nếu chưa), KHÔNG có phải đóng / còn lại / trạng thái.
     */
    public Optional<FeeBalance> balanceOf(long householdId, long feeId) {
        context.require(Permission.FEE_VIEW);
        Fee fee = fees.get(feeId);
        return db.read(c -> {
            if (fee.type() == FeeType.VOLUNTARY) {
                List<FeeBalance> rows = payments.voluntaryContributions(c, feeId, householdId);
                if (!rows.isEmpty()) {
                    return Optional.of(rows.get(0));
                }
                return households.findById(c, householdId).map(h -> FeeBalance.voluntary(h.id(), h.apartmentNumber(), h.ownerName(),
                        fee.id(), fee.name(), fee.period(), BigDecimal.ZERO.setScale(2), 0));
            }
            List<FeeBalance> rows = payments.mandatoryBalances(c, feeId, householdId, null);
            return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
        });
    }

    /**
     * [S2-T24][S2-T27] Mọi khoản thu của một hộ: khoản bắt buộc đã có khoản phải thu (kèm phải đóng, đã nộp, còn lại, trạng thái) rồi khoản
     * TỰ NGUYỆN đang áp dụng hoặc hộ đã đóng góp (chỉ có đã đóng góp, không có số bắt buộc và số còn thiếu, AC-US21-01).
     */
    public List<FeeBalance> balancesOfHousehold(long householdId) {
        context.require(Permission.FEE_VIEW);
        List<Fee> activeVoluntary = fees.list(FeeType.VOLUNTARY, FeeStatus.ACTIVE);
        return db.read(c -> {
            List<FeeBalance> result = new ArrayList<>(payments.mandatoryBalances(c, null, householdId, null));
            List<FeeBalance> contributions = payments.voluntaryContributions(c, null, householdId);
            result.addAll(contributions);
            Optional<Household> household = households.findById(c, householdId);
            for (Fee fee : activeVoluntary) {
                boolean has = contributions.stream().anyMatch(b -> b.feeId() == fee.id());
                if (!has && household.isPresent()) {
                    Household h = household.get();
                    result.add(FeeBalance.voluntary(h.id(), h.apartmentNumber(), h.ownerName(), fee.id(), fee.name(), fee.period(),
                            BigDecimal.ZERO.setScale(2), 0));
                }
            }
            return result;
        });
    }

    /**
     * [S2-T24] Số dư của mọi hộ cho MỘT khoản thu, theo số căn hộ (màn hình Khoản phải thu và Thanh toán dùng để hiển thị trạng thái).
     * Khoản bắt buộc: mọi hộ có khoản phải thu. Khoản tự nguyện: chỉ hộ ĐÃ đóng góp (hộ chưa đóng góp không có dòng, không bị coi là nợ).
     */
    public List<FeeBalance> balancesOfFee(long feeId) {
        context.require(Permission.FEE_VIEW);
        Fee fee = fees.get(feeId);
        return db.read(c -> fee.type() == FeeType.VOLUNTARY
                ? payments.voluntaryContributions(c, feeId, null)
                : payments.mandatoryBalances(c, feeId, null, null));
    }

    /** Lịch sử thanh toán (mới nhất trước), lọc theo hộ và/hoặc khoản thu (null = không lọc). */
    public List<Payment> history(Long householdId, Long feeId) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> payments.list(c, householdId, feeId));
    }

    public Payment get(long id) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> payments.findById(c, id).orElseThrow(() -> new NotFoundException("Không tìm thấy thanh toán.")));
    }
    // <<< [S2-T20][S2-T23][S2-T24] kết thúc

    // >>> [S2-T27] bắt đầu: truy vấn nợ / chưa đóng DÙNG CHUNG, loại khoản thu tự nguyện (Sprint 3 thống kê gọi lại)
    /**
     * [S2-T27] AC-US21-02: các khoản BẮT BUỘC còn phải đóng ({@code remaining > 0}), theo số căn hộ; {@code feeId} null = mọi khoản thu.
     * Khoản thu TỰ NGUYỆN không bao giờ có mặt (không phải nợ): hộ chưa đóng góp không xuất hiện và không có khoản nợ nào. Thống kê / báo cáo
     * Sprint 3 PHẢI gọi hàm này (hoặc {@link PaymentDao#outstanding}) thay vì tự tính nợ để khoản tự nguyện được loại ở MỘT chỗ.
     * Khoản phải thu của khoản thu đã ngừng áp dụng vẫn được tính vào nợ (nợ đã phát sinh không mất đi khi ngừng áp dụng; ĐỀ XUẤT).
     */
    public List<FeeBalance> outstandingDues(Long feeId) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> payments.outstanding(c, feeId, null));
    }

    /** [S2-T27] Tổng số tiền còn nợ của một hộ (chỉ khoản bắt buộc), 0 nếu không nợ. */
    public BigDecimal totalOutstanding(long householdId) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> payments.outstanding(c, null, householdId).stream()
                .map(FeeBalance::remaining).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add));
    }
    // <<< [S2-T27] kết thúc

    // >>> [S2-T20][S2-T23] bắt đầu: điểm nối cho khối D (sửa / hủy thanh toán, tính lại trạng thái): hàm dùng trong giao dịch của khối D, không kiểm tra quyền
    /**
     * [S2-T20][S2-T23] Số dư và trạng thái HIỆN TẠI của một khoản phải thu, tính lại từ các thanh toán còn hiệu lực. Khối D gọi hàm này
     * trong giao dịch của mình SAU khi sửa số tiền / hủy một thanh toán (S2-T32): trạng thái không lưu thành cột nên không có gì phải cập nhật.
     * Khối D phải khóa khoản phải thu trước bằng {@link PaymentDao#lockReceivable}. Không kiểm tra quyền (service gọi tự kiểm tra).
     */
    public FeeBalance balanceOfReceivable(Connection c, long receivableId) throws SQLException {
        return payments.balanceOfReceivable(c, receivableId).orElseThrow(() -> new NotFoundException("Không tìm thấy khoản phải thu."));
    }
    // <<< [S2-T20][S2-T23] kết thúc

    // >>> [S2-T29] bắt đầu: quy tắc tính lại trạng thái khoản thu khi sửa / hủy thanh toán (OQ-14) - ĐỀ XUẤT, chờ PO chốt, MỘT chỗ đổi
    /**
     * [S2-T29] ĐỀ XUẤT, CHỜ PO CHỐT (OQ-14; việc thống nhất với PO CHƯA thực hiện, xem {@code docs/Luu_Y_Cho_PO_S2.md} mục D1). Quy tắc DUY NHẤT
     * quyết định sửa / hủy một thanh toán làm đổi trạng thái khoản thu thế nào; {@link #edit} và {@link #cancel} đọc quy tắc này mỗi lần chạy.
     * Muốn đổi theo quyết định của PO chỉ sửa dòng này.
     */
    public static final StatusRecalculationRule DEFAULT_RECALCULATION_RULE = StatusRecalculationRule.RECOMPUTE_FROM_ACTIVE;

    private StatusRecalculationRule recalculationRule = DEFAULT_RECALCULATION_RULE;

    /** Chỉ để kiểm thử phương án khác của quy tắc (cùng gói); chạy thật luôn dùng {@link #DEFAULT_RECALCULATION_RULE}. */
    void useRecalculationRule(StatusRecalculationRule rule) {
        this.recalculationRule = rule;
    }
    // <<< [S2-T29] kết thúc



}
