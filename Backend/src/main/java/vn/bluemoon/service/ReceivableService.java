package vn.bluemoon.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import vn.bluemoon.dao.DuplicateKeyException;
import vn.bluemoon.dao.HouseholdDao;
import vn.bluemoon.dao.ReceivableDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.Receivable;
import vn.bluemoon.model.RoundingRule;

/**
 * Nghiệp vụ khoản phải thu (US-19, US-20).
 * [S2-T11] Sinh số tiền = diện tích x đơn giá, làm tròn theo {@link ReceivableCalculator#DEFAULT_ROUNDING}, chụp lại diện tích và đơn giá.
 * [S2-T12] Chống trùng cùng (hộ, khoản thu, kỳ): kiểm tra trước + ràng buộc UNIQUE.
 * [S2-T13] {@link #generate}: sinh cho một khoản thu, bỏ qua và báo các hộ có diện tích không hợp lệ.
 * [S2-T15] {@link #explain}: diễn giải cách tính.
 *
 * <p>Quyền (dùng quyền có sẵn, xem docs/Ma_Tran_Vai_Tro_S2.md): sinh khoản phải thu cần FEE_EDIT (thay đổi số tiền phải thu);
 * xem danh sách và diễn giải cách tính cần FEE_VIEW (Thủ quỹ có quyền này nên giải thích được số tiền cho hộ).
 */
public final class ReceivableService {

    // >>> [S2-T10][S2-T11][S2-T12][S2-T13][S2-T15] bắt đầu: thành phần phụ thuộc và kiểm tra quyền qua SessionContext
    private final Database db;
    private final ReceivableDao receivables;
    private final HouseholdDao households;
    private final FeeService fees;
    private final SessionContext context;

    public ReceivableService(Database db, ReceivableDao receivables, HouseholdDao households, FeeService fees,
                             SessionContext context) {
        this.db = db;
        this.receivables = receivables;
        this.households = households;
        this.fees = fees;
        this.context = context;
    }
    // <<< [S2-T10][S2-T11][S2-T12][S2-T13][S2-T15] kết thúc

    // >>> [S2-T11][S2-T12][S2-T13] bắt đầu: sinh khoản phải thu cho một khoản thu (tính tiền, chống trùng, bỏ qua hộ diện tích không hợp lệ)
    /**
     * [S2-T13] AC-US19: sinh khoản phải thu cho khoản thu {@code feeId} (kỳ lấy từ chính khoản thu) cho mọi hộ, trong MỘT giao dịch.
     * <ul>
     * <li>Khoản thu phải đang áp dụng ({@link FeeService#requireActive}) và là khoản bắt buộc có cách tính; khoản tự nguyện bị từ chối
     * (khoản tự nguyện không phải khoản nợ, US-21).</li>
     * <li>[S2-T11] Mỗi hộ nhận số tiền = diện tích x đơn giá hiện hành, làm tròn một lần theo {@link ReceivableCalculator#DEFAULT_ROUNDING};
     * diện tích, đơn giá và quy tắc làm tròn được CHỤP vào khoản phải thu (AC-US19-01, AC-US17-01). Khoản cố định mỗi hộ (FIXED) lấy đơn giá
     * làm số tiền, không phụ thuộc diện tích.</li>
     * <li>[S2-T12] Hộ đã có khoản phải thu cho khoản thu và kỳ này được giữ nguyên, không tạo bản ghi trùng và được liệt kê trong kết quả
     * (AC-US19-02). Sinh lại sau khi có hộ mới chỉ tạo phần còn thiếu.</li>
     * <li>Hộ không có diện tích hoặc diện tích bằng 0 (khi tính theo m²) bị bỏ qua và nằm trong cảnh báo (AC-US19-03).</li>
     * </ul>
     */
    public ReceivableGeneration generate(long feeId) {
        Session session = context.require(Permission.FEE_EDIT);
        try {
            return db.inTransaction(c -> {
                Fee fee = fees.requireActive(c, feeId);
                if (fee.type() != FeeType.MANDATORY || fee.calcBasis() == null) {
                    throw new ValidationException(Map.of("fee", "Khoản thu \"" + fee.name()
                            + "\" là khoản tự nguyện nên không sinh khoản phải thu (không phải khoản nợ)."));
                }
                // Đơn giá của lần lưu sau cùng (= đơn giá đang hiển thị), KHÔNG chọn theo đồng hồ máy (F2)
                BigDecimal unitPrice = fees.latestUnitPrice(c, feeId).orElseThrow(() -> new ValidationException(
                        Map.of("fee", "Khoản thu \"" + fee.name() + "\" chưa có đơn giá hiện hành.")));
                RoundingRule rule = ReceivableCalculator.DEFAULT_ROUNDING;
                String periodKey = periodKey(fee);
                Set<Long> existing = receivables.householdIdsWithReceivable(c, feeId, periodKey);  // [S2-T12] kiểm tra trước

                List<Receivable> created = new ArrayList<>();
                List<Household> alreadyExisting = new ArrayList<>();
                List<ReceivableGeneration.Skipped> skipped = new ArrayList<>();
                for (Household household : households.search(c, "")) {
                    if (existing.contains(household.id())) {
                        alreadyExisting.add(household);
                        continue;
                    }
                    boolean perM2 = fee.calcBasis() == FeeCalcBasis.PER_M2;
                    if (perM2 && !ReceivableCalculator.isValidArea(household.areaM2())) {
                        skipped.add(new ReceivableGeneration.Skipped(household, household.areaM2() == null
                                ? "chưa có diện tích" : "diện tích bằng 0 hoặc không hợp lệ"));
                        continue;
                    }
                    BigDecimal area = perM2 ? household.areaM2() : null;  // FIXED: diện tích không phải đầu vào, không chụp
                    BigDecimal amount = ReceivableCalculator.amount(fee.calcBasis(), area, unitPrice, rule);
                    if (amount.signum() <= 0) {
                        skipped.add(new ReceivableGeneration.Skipped(household, "số tiền sau khi làm tròn bằng 0"));
                        continue;
                    }
                    long id = receivables.insert(c, household.id(), feeId, fee.period(), periodKey, fee.calcBasis(), area,
                            unitPrice, rule, amount, session.username());
                    created.add(new Receivable(id, household.id(), household.apartmentNumber(), household.ownerName(), feeId,
                            fee.name(), fee.period(), fee.calcBasis(), area, unitPrice, rule, amount));
                }
                return new ReceivableGeneration(fee, rule, created, alreadyExisting, skipped);
            });
        } catch (DuplicateKeyException e) {
            // [S2-T12] hai người sinh cùng lúc: ràng buộc UNIQUE của CSDL là chốt cuối, giao dịch đã được hoàn tác
            throw new ValidationException(Map.of("fee",
                    "Có người khác vừa sinh khoản phải thu cho khoản thu này. Hãy mở lại danh sách rồi sinh lại."));
        }
    }

    /** Kỳ chuẩn hóa (NFC, chữ thường) để so trùng, CÙNG hàm chuẩn hóa với khoản thu ({@link FeeService#key}). */
    private static String periodKey(Fee fee) {
        return FeeService.key(fee.period());
    }
    // <<< [S2-T11][S2-T12][S2-T13] kết thúc

    // >>> [S2-T10][S2-T15] bắt đầu: xem khoản phải thu và diễn giải cách tính (quyền xem khoản thu)
    /** Các khoản phải thu của một khoản thu, theo số căn hộ. */
    public List<Receivable> listByFee(long feeId) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> receivables.listByFee(c, feeId));
    }

    /** Các khoản phải thu của một hộ (khối thanh toán dùng để chọn khoản thu cho hộ). */
    public List<Receivable> listByHousehold(long householdId) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> receivables.listByHousehold(c, householdId));
    }

    /** Khoản phải thu của một hộ cho một khoản thu, rỗng nếu chưa sinh. */
    public Optional<Receivable> find(long householdId, long feeId) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> receivables.findByHouseholdAndFee(c, householdId, feeId));
    }

    public Receivable get(long id) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> receivables.findById(c, id).orElseThrow(ReceivableService::notFound));
    }

    /** [S2-T15] AC-US20: diễn giải cách tính của một khoản phải thu từ các giá trị ĐÃ LƯU lúc sinh. */
    public ReceivableExplanation explain(long id) {
        return new ReceivableExplanation(get(id));
    }

    private static NotFoundException notFound() {
        return new NotFoundException("Không tìm thấy khoản phải thu.");
    }
    // <<< [S2-T10][S2-T15] kết thúc
}
