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
import vn.bluemoon.dao.PaymentRevisionDao;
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
import vn.bluemoon.model.PaymentRevision;
import vn.bluemoon.model.PaymentRevisionType;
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

    // >>> [S2-T30][S2-T31][S2-T32] bắt đầu: sửa và hủy thanh toán kèm lý do bắt buộc, giữ giá trị cũ, khóa dòng, tính lại trạng thái trong cùng một giao dịch
    private static final int REASON_MAX = 500;

    private final PaymentRevisionDao revisions = new PaymentRevisionDao();

    /**
     * [S2-T31] US-26 / AC-US26-02: SỬA số tiền, ngày nộp, hình thức của một thanh toán còn hiệu lực. Lý do bắt buộc (AC-US26-03). Giá trị cũ được
     * ghi vào {@code payment_revisions} (không mất lịch sử); trạng thái khoản thu được tính lại từ các thanh toán còn hiệu lực (AC-US26-04).
     * Khoản BẮT BUỘC: tổng sau khi sửa không được vượt số phải đóng. Thanh toán đã hủy không sửa được. Mọi thứ trong MỘT giao dịch, có khóa.
     * Cần {@link Permission#PAYMENT_RECORD} (xem Ma_Tran_Vai_Tro_S2.md khối D). Lỗi theo khoá: amount, paidOn, method, reason, payment.
     */
    public PaymentCorrection edit(long paymentId, PaymentEditForm form) {
        Session session = context.require(Permission.PAYMENT_RECORD);
        Errors errors = new Errors();
        BigDecimal amount = parseAmount(form.amountText(), errors);
        LocalDate paidOn = InputParsers.requireDate(form.paidOnText(), "paidOn", "Ngày nộp", errors);
        if (paidOn != null && paidOn.isAfter(LocalDate.now(clock))) {
            errors.add("paidOn", "Ngày nộp không được ở tương lai.");
        }
        if (form.method() == null) {
            errors.add("method", "Hình thức thanh toán là bắt buộc.");
        }
        String reason = InputParsers.requireText(form.reasonText(), "reason", "Lý do", REASON_MAX, errors);
        errors.throwIfAny();

        return db.inWriteTransaction(c -> {  // READ COMMITTED, xem record (F1)
            Payment p = lockAndReload(c, paymentId);
            requireStillActive(p, "sửa");
            FeeBalance before = currentBalance(c, p);
            guardSettled(before, p, "sửa");
            if (amount.compareTo(p.amount()) == 0 && paidOn.equals(p.paidOn()) && form.method() == p.method()) {
                throw new ValidationException(Map.of("payment", "Không có giá trị nào thay đổi (số tiền, ngày nộp, hình thức đều như cũ)."));
            }
            if (!before.voluntary()) {
                BigDecimal othersPaid = before.paid().subtract(p.amount());
                BigDecimal allowed = before.amountDue().subtract(othersPaid);
                if (amount.compareTo(allowed) > 0) {
                    throw new ValidationException(Map.of("amount", "Số tiền " + Money.format(amount) + " lớn hơn số tiền tối đa có thể nhập "
                            + Money.format(allowed) + " (phải đóng " + Money.format(before.amountDue()) + ", các thanh toán khác đã nộp "
                            + Money.format(othersPaid) + "). Hãy nhập tối đa " + Money.format(allowed) + "."));
                }
            }
            if (revisions.updateDetails(c, paymentId, amount, paidOn, form.method()) != 1) {
                throw changedByAnother(p);  // phòng thủ: đã khóa và đọc lại nên thường không tới đây (F1)
            }
            long revisionId = revisions.insert(c, paymentId, PaymentRevisionType.EDIT, reason, p.amount(), p.paidOn(), p.method(),
                    amount, paidOn, form.method(), session.username(), now());
            Payment updated = payments.findById(c, paymentId).orElseThrow();
            return new PaymentCorrection(updated, revisions.findById(c, revisionId).orElseThrow(), before, currentBalance(c, updated));
        });
    }

    /**
     * [S2-T31] US-26 / AC-US26-01: HỦY một thanh toán còn hiệu lực. Lý do bắt buộc (AC-US26-03). Dòng gốc được GIỮ, chỉ đổi trạng thái thành
     * Đã hủy và không còn được cộng vào các tổng; không khôi phục được (cần thì ghi nhận thanh toán mới). Trạng thái khoản thu được tính lại
     * (Đã đóng có thể quay về Đóng một phần / Chưa đóng, AC-US26-04). Cần {@link Permission#PAYMENT_RECORD}. Lỗi theo khoá: reason, payment.
     */
    public PaymentCorrection cancel(long paymentId, String reasonText) {
        Session session = context.require(Permission.PAYMENT_RECORD);
        Errors errors = new Errors();
        String reason = InputParsers.requireText(reasonText, "reason", "Lý do", REASON_MAX, errors);
        errors.throwIfAny();

        return db.inWriteTransaction(c -> {  // READ COMMITTED, xem record (F1)
            Payment p = lockAndReload(c, paymentId);
            requireStillActive(p, "hủy");
            FeeBalance before = currentBalance(c, p);
            guardSettled(before, p, "hủy");
            if (revisions.markCancelled(c, paymentId) != 1) {
                throw changedByAnother(p);  // phòng thủ: đã khóa và đọc lại nên thường không tới đây (F1)
            }
            long revisionId = revisions.insert(c, paymentId, PaymentRevisionType.CANCEL, reason, p.amount(), p.paidOn(), p.method(),
                    null, null, null, session.username(), now());
            Payment updated = payments.findById(c, paymentId).orElseThrow();
            return new PaymentCorrection(updated, revisions.findById(c, revisionId).orElseThrow(), before, currentBalance(c, updated));
        });
    }

    /**
     * [S2-T32] Khóa theo ĐÚNG thứ tự của {@link #record}: khoản phải thu trước ({@link PaymentDao#lockReceivable}, nếu là khoản bắt buộc) rồi tới
     * dòng thanh toán, và đọc lại thanh toán SAU khi đã khóa để thấy thao tác của người đến trước (tránh hủy hai lần, sửa sau khi hủy).
     * Việc "đọc lại sau khi khóa" chỉ thấy dữ liệu mới nhất khi giao dịch chạy ở READ COMMITTED ({@link Database#inWriteTransaction}); ở
     * REPEATABLE READ của MySQL, câu SELECT thường vẫn đọc ảnh chụp cũ (phát hiện F1 của lần rà soát Opus).
     */
    private Payment lockAndReload(Connection c, long paymentId) throws SQLException {
        Payment current = payments.findById(c, paymentId).orElseThrow(() -> new NotFoundException("Không tìm thấy thanh toán."));
        if (current.receivableId() != null) {
            payments.lockReceivable(c, current.receivableId());
        }
        revisions.lockPayment(c, paymentId);
        return payments.findById(c, paymentId).orElseThrow(() -> new NotFoundException("Không tìm thấy thanh toán."));
    }

    /** Thông báo nghiệp vụ (thay cho lỗi kỹ thuật) khi thanh toán vừa bị người khác sửa / hủy giữa chừng. */
    private static ValidationException changedByAnother(Payment p) {
        return new ValidationException(Map.of("payment", "Thanh toán " + Money.format(p.amount()) + " của hộ " + p.apartmentNumber()
                + " vừa được người khác sửa hoặc hủy nên thao tác của bạn không được thực hiện. Hãy mở lại Lịch sử thanh toán để xem trạng thái mới."));
    }

    private static void requireStillActive(Payment p, String verb) {
        if (!p.isActive()) {
            throw new ValidationException(Map.of("payment", "Thanh toán này đã bị hủy nên không thể " + verb
                    + ". Thanh toán đã hủy là bản ghi cuối cùng; hãy ghi nhận thanh toán mới nếu cần."));
        }
    }

    /** [S2-T29] Áp dụng quy tắc đã chọn: phương án BLOCK_WHEN_SETTLED chặn sửa / hủy khoản bắt buộc đã đóng đủ. */
    private void guardSettled(FeeBalance before, Payment p, String verb) {
        if (recalculationRule == StatusRecalculationRule.BLOCK_WHEN_SETTLED && before.status() == CollectionStatus.PAID) {
            throw new ValidationException(Map.of("payment", "Khoản thu \"" + p.feeName() + "\" của hộ " + p.apartmentNumber()
                    + " đã đóng đủ nên theo quy tắc hiện hành không thể " + verb + " thanh toán này."));
        }
    }

    /**
     * [S2-T32] TÍNH LẠI số dư / trạng thái từ các thanh toán CÒN HIỆU LỰC, bằng đúng hàm của khối C: khoản bắt buộc qua
     * {@link #balanceOfReceivable} (CollectionStatus.of), khoản tự nguyện qua tổng đóng góp (về 0 khi đóng góp cuối cùng bị hủy, không lỗi).
     */
    private FeeBalance currentBalance(Connection c, Payment p) throws SQLException {
        if (p.receivableId() != null) {
            return balanceOfReceivable(c, p.receivableId());
        }
        List<FeeBalance> rows = payments.voluntaryContributions(c, p.feeId(), p.householdId());
        return rows.isEmpty()
                ? FeeBalance.voluntary(p.householdId(), p.apartmentNumber(), p.ownerName(), p.feeId(), p.feeName(), p.period(),
                        BigDecimal.ZERO.setScale(2), 0)
                : rows.get(0);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
    // <<< [S2-T30][S2-T31][S2-T32] kết thúc

    // >>> [S2-T30][S2-T31] bắt đầu: xem lịch sử sửa / hủy (giá trị cũ, lý do, người thao tác) để hiển thị cạnh lịch sử thanh toán
    /** [S2-T30] Lịch sử sửa / hủy (cũ nhất trước), lọc theo hộ và/hoặc khoản thu (null = không lọc). Cần {@link Permission#FEE_VIEW}. */
    public List<PaymentRevision> revisions(Long householdId, Long feeId) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> revisions.list(c, null, householdId, feeId));
    }

    /** [S2-T30] Lịch sử sửa / hủy của MỘT thanh toán. Cần {@link Permission#FEE_VIEW}. */
    public List<PaymentRevision> revisionsOf(long paymentId) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> revisions.list(c, paymentId, null, null));
    }

    /**
     * [S2-T31] Mô tả một dòng lịch sử cho người đọc, giá trị cũ rồi mới, ví dụ {@code Số tiền: 100.000 đ -> 120.000 đ; Ngày nộp: 02/11/2026 ->
     * 03/11/2026}; dòng hủy ghi các giá trị đã bị hủy. Số tiền qua {@link Money#format}.
     */
    public static String describeRevision(PaymentRevision r) {
        if (r.type() == PaymentRevisionType.CANCEL) {
            return "Hủy thanh toán " + Money.format(r.oldAmount()) + ", nộp ngày " + InputParsers.format(r.oldPaidOn()) + ", "
                    + r.oldMethod();
        }
        List<String> parts = new ArrayList<>();
        if (r.oldAmount().compareTo(r.newAmount()) != 0) {
            parts.add("Số tiền: " + Money.format(r.oldAmount()) + " -> " + Money.format(r.newAmount()));
        }
        if (!r.oldPaidOn().equals(r.newPaidOn())) {
            parts.add("Ngày nộp: " + InputParsers.format(r.oldPaidOn()) + " -> " + InputParsers.format(r.newPaidOn()));
        }
        if (r.oldMethod() != r.newMethod()) {
            parts.add("Hình thức: " + r.oldMethod() + " -> " + r.newMethod());
        }
        return "Sửa " + String.join("; ", parts);
    }
    // <<< [S2-T30][S2-T31] kết thúc

    // >>> [S2-T35] bắt đầu: biên lai của một thanh toán (in được, đánh dấu rõ thanh toán đã hủy)
    /**
     * [S2-T35] US-25: dựng biên lai của một thanh toán (kể cả đã hủy, khi đó biên lai mang dấu {@link PaymentReceipt#CANCELLED_MARK}).
     * Cần {@link Permission#PAYMENT_RECORD} (nhãn quyền trong Sprint 1 là "Ghi nhận / in phiếu thu"). Mẫu là ĐỀ XUẤT, chờ PO (OQ-06).
     */
    public PaymentReceipt receipt(long paymentId) {
        context.require(Permission.PAYMENT_RECORD);
        return db.read(c -> {
            Payment p = payments.findById(c, paymentId).orElseThrow(() -> new NotFoundException("Không tìm thấy thanh toán."));
            Receivable receivable = p.receivableId() == null ? null : receivables.findById(c, p.receivableId()).orElse(null);
            return new PaymentReceipt(p, receivable, revisions.list(c, paymentId, null, null));
        });
    }
    // <<< [S2-T35] kết thúc
}
