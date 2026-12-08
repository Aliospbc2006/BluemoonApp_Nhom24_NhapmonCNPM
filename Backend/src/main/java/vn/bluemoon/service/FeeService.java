package vn.bluemoon.service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import vn.bluemoon.dao.DuplicateKeyException;
import vn.bluemoon.dao.FeeDao;
import vn.bluemoon.dao.FeePriceVersionDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.Fee;
import vn.bluemoon.model.FeeCalcBasis;
import vn.bluemoon.model.FeePriceVersion;
import vn.bluemoon.model.FeeStatus;
import vn.bluemoon.model.FeeType;

/**
 * Nghiệp vụ khoản thu.
 * [S2-T03] create: kiểm tra dữ liệu theo loại khoản thu, chặn trùng cùng tên + cùng kỳ (AC-US16).
 * [S2-T05] Phiên bản đơn giá: currentUnitPrice / unitPriceAt / priceHistory.
 * [S2-T07] update (đổi đơn giá / hạn nộp), deactivate / reactivate, delete có chặn khoản thu đã sử dụng (AC-US17).
 *
 * <p>Quyền (dùng quyền có sẵn của ma trận Sprint 1, xem docs/Ma_Tran_Vai_Tro_S2.md): FEE_EDIT cho tạo, đổi hạn nộp, ngừng áp dụng /
 * áp dụng lại, xóa; PRICE_EDIT thêm cho việc đổi đơn giá; FEE_VIEW cho xem.
 */
public final class FeeService {

    // >>> [S2-T01][S2-T03][S2-T05][S2-T07] bắt đầu: thành phần phụ thuộc, SessionContext kiểm tra quyền, đồng hồ và danh sách cổng "đã sử dụng"
    private final Database db;
    private final FeeDao fees;
    private final FeePriceVersionDao prices;
    private final SessionContext context;
    private final Clock clock;
    private final List<FeeUsageGate> usageGates;

    /** @param usageGates các cổng cho biết khoản thu đã được sử dụng chưa (xem {@link FeeUsageGate}); rỗng nếu chưa có gì tham chiếu */
    public FeeService(Database db, FeeDao fees, FeePriceVersionDao prices, SessionContext context, Clock clock,
                      List<FeeUsageGate> usageGates) {
        this.db = db;
        this.fees = fees;
        this.prices = prices;
        this.context = context;
        this.clock = clock;
        this.usageGates = List.copyOf(usageGates);
    }
    // <<< [S2-T01][S2-T03][S2-T05][S2-T07] kết thúc

    // >>> [S2-T03] bắt đầu: tạo khoản thu: kiểm tra theo loại, chặn trùng tên + kỳ, không lưu gì khi có lỗi
    /**
     * [S2-T03] AC-US16: tạo khoản thu.
     * <ul>
     * <li>Bắt buộc: phải có đơn giá > 0 và cách tính (AC-US16-02); đơn giá ghi thành phiên bản đơn giá đầu tiên ([S2-T05]).</li>
     * <li>Tự nguyện: không có số tiền cố định, đơn giá phải để trống (AC-US16-03).</li>
     * <li>Cùng tên + cùng kỳ (không phân biệt hoa thường, khoảng trắng thừa) bị từ chối (AC-US16-04).</li>
     * </ul>
     * Mọi lỗi dữ liệu được báo đồng thời theo từng trường qua {@link ValidationException}; khi có lỗi không ghi gì vào DB.
     */
    public Fee create(FeeForm form) {
        Session session = context.require(Permission.FEE_EDIT);
        Fee fee = validateNew(form);
        String nameKey = key(fee.name());
        String periodKey = key(fee.period());
        LocalDateTime now = now();
        try {
            long id = db.inTransaction(c -> {
                if (fees.existsByKeys(c, nameKey, periodKey)) {
                    throw duplicate(fee);
                }
                long newId = fees.insert(c, fee, nameKey, periodKey, session.username());
                if (fee.unitPrice() != null) {
                    prices.insert(c, newId, fee.unitPrice(), now, session.username());  // [S2-T05] phiên bản đơn giá đầu tiên
                }
                return newId;
            });
            return new Fee(id, fee.name(), fee.type(), fee.period(), fee.calcBasis(), fee.unitPrice(), fee.dueDate(),
                    fee.status());
        } catch (DuplicateKeyException e) {
            throw duplicate(fee);  // hai người lưu cùng lúc: ràng buộc UNIQUE của DB là chốt cuối
        }
    }

    private static ValidationException duplicate(Fee fee) {
        // <<< [S2-T03] kết thúc
        // >>> [S3-T33] bắt đầu: báo trùng khoản thu kèm cách khắc phục (AC-US40-03, rà soát R-12)
        return new ValidationException(Map.of("name",
                "Khoản thu \"" + fee.name() + "\" của kỳ \"" + fee.period() + "\" đã tồn tại. Hãy đổi tên khoản thu hoặc kỳ thu."));
        // <<< [S3-T33] kết thúc
        // >>> [S2-T03] bắt đầu: đóng hàm báo trùng
    }

    /** Kiểm tra form tạo mới; có lỗi thì ném ValidationException (chưa ghi gì). */
    private static Fee validateNew(FeeForm form) {
        Errors errors = new Errors();
        String name = InputParsers.requireText(collapse(form.name()), "name", "Tên khoản thu", 150, errors);
        String period = InputParsers.requireText(collapse(form.period()), "period", "Kỳ hoặc đợt thu", 50, errors);
        LocalDate dueDate = InputParsers.requireDate(form.dueDateText(), "dueDate", "Hạn nộp", errors);
        FeeType type = form.type();
        BigDecimal price = null;
        FeeCalcBasis basis = null;
        if (type == null) {
            errors.add("type", "Loại khoản thu là bắt buộc.");
        } else if (type == FeeType.MANDATORY) {
            basis = form.calcBasis();
            if (basis == null) {
                errors.add("calcBasis", "Cách tính là bắt buộc đối với khoản thu bắt buộc.");
            }
            price = requiredPrice(form.unitPriceText(), errors);
        } else if (!isBlank(form.unitPriceText())) {
            errors.add("unitPrice", "Khoản thu tự nguyện không có số tiền cố định, hãy để trống đơn giá.");
        }
        errors.throwIfAny();
        return new Fee(0, name, type, period, basis, price, dueDate, FeeStatus.ACTIVE);
    }

    /** Đơn giá của khoản thu bắt buộc: không được rỗng (AC-US16-02), phải là số tiền dương hợp lệ. */
    private static BigDecimal requiredPrice(String text, Errors errors) {
        if (isBlank(text)) {
            errors.add("unitPrice", "Đơn giá là bắt buộc đối với khoản thu bắt buộc.");
            return null;
        }
        return Money.parsePositive(text, "unitPrice", "Đơn giá", errors);
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    /**
     * Cắt khoảng trắng hai đầu, gộp khoảng trắng liên tiếp thành một dấu cách và đưa về Unicode NFC (bộ gõ "Unicode tổ hợp" sinh dạng NFD:
     * chữ cái + dấu rời; nếu không chuẩn hóa thì "Phí" dạng NFC và NFD là hai chuỗi khác nhau và lọt chặn trùng, F3). Tên và kỳ lưu vào DB cũng
     * là dạng NFC.
     */
    private static String collapse(String text) {
        return text == null ? null : Normalizer.normalize(text.trim().replaceAll("\\s+", " "), Normalizer.Form.NFC);
    }

    /** Chuẩn hóa để so trùng: NFC rồi chữ thường (không phụ thuộc ngôn ngữ máy). Cột {@code name_key}/{@code period_key} so theo byte (utf8mb4_bin). */
    static String key(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
    }
    // <<< [S2-T03] kết thúc

    // >>> [S2-T01][S2-T07] bắt đầu: xem danh sách / chi tiết khoản thu và danh sách được chọn khi sinh phải thu, ghi nhận thanh toán
    /** Danh sách khoản thu kể cả đã ngừng áp dụng (cho lịch sử và báo cáo). {@code type}/{@code status} null = không lọc. */
    public List<Fee> list(FeeType type, FeeStatus status) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> fees.list(c, type, status));
    }

    /**
     * [S2-T07] AC-US17-03: các khoản thu được đưa ra để CHỌN khi sinh khoản phải thu hoặc ghi nhận thanh toán, chỉ gồm khoản
     * đang áp dụng. Màn hình của khối B, C dùng hàm này thay vì {@link #list}.
     */
    public List<Fee> listSelectable() {
        return list(null, FeeStatus.ACTIVE);
    }

    public Fee get(long id) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> fees.findById(c, id).orElseThrow(FeeService::notFound));
    }

    private static NotFoundException notFound() {
        return new NotFoundException("Không tìm thấy khoản thu.");
    }
    // <<< [S2-T01][S2-T07] kết thúc

    // >>> [S2-T07] bắt đầu: kiểm tra khoản thu còn áp dụng, dùng bên trong giao dịch của khối khác (AC-US17-03)
    /**
     * [S2-T07] AC-US17-03: khoản thu phải đang áp dụng mới được dùng để sinh khoản phải thu hoặc ghi nhận thanh toán mới.
     * Khối B, C gọi hàm này TRONG giao dịch của mình (không kiểm tra quyền ở đây; quyền do service gọi tự kiểm tra) để chặn ở
     * tầng service, không chỉ ẩn khỏi danh sách chọn. Ném NotFoundException hoặc ValidationException (khoá "fee").
     */
    public Fee requireActive(java.sql.Connection c, long feeId) throws SQLException {
        Fee fee = fees.findById(c, feeId).orElseThrow(FeeService::notFound);
        if (!fee.isActive()) {
            throw new ValidationException(Map.of("fee",
                    "Khoản thu \"" + fee.name() + "\" đã ngừng áp dụng nên không thể chọn."));
        }
        return fee;
    }
    // <<< [S2-T07] kết thúc

    // >>> [S2-T05] bắt đầu: đơn giá hiện hành, đơn giá tại một thời điểm, lịch sử đơn giá
    /** [S2-T05] Đơn giá hiện hành của khoản thu; rỗng với khoản thu tự nguyện. */
    public Optional<BigDecimal> currentUnitPrice(long feeId) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> currentUnitPrice(c, feeId));
    }

    /**
     * [S2-T05] Đơn giá theo ĐỒNG HỒ máy đang chạy (phiên bản có hiệu lực tại giờ hiện tại). Dùng để đối soát / hiển thị theo thời điểm; KHÔNG dùng
     * để sinh khoản phải thu vì phụ thuộc đồng hồ máy (xem {@link #latestUnitPrice}, phát hiện F2). Không kiểm tra quyền.
     */
    public Optional<BigDecimal> currentUnitPrice(java.sql.Connection c, long feeId) throws SQLException {
        return unitPriceAt(c, feeId, now());
    }

    /**
     * [S2-T05][S2-T42] Đơn giá do lần lưu SAU CÙNG đặt (không phụ thuộc đồng hồ máy), bằng đúng {@code fees.unit_price} mà người dùng đang
     * thấy. Khối B dùng hàm này TRONG giao dịch khi sinh khoản phải thu rồi sao chép giá vào khoản phải thu, để đơn giá chụp luôn bằng đơn giá
     * đang hiển thị kể cả khi đồng hồ các máy lệch nhau (F2). Không kiểm tra quyền (service gọi tự kiểm tra).
     */
    public Optional<BigDecimal> latestUnitPrice(java.sql.Connection c, long feeId) throws SQLException {
        return prices.lastSaved(c, feeId).map(FeePriceVersion::unitPrice);
    }

    /** [S2-T05] Đơn giá có hiệu lực tại thời điểm {@code at} (kiểm tra, đối soát); rỗng nếu chưa có phiên bản nào tới lúc đó. */
    public Optional<BigDecimal> unitPriceAt(java.sql.Connection c, long feeId, LocalDateTime at) throws SQLException {
        return prices.priceAt(c, feeId, at.truncatedTo(ChronoUnit.SECONDS)).map(FeePriceVersion::unitPrice);
    }

    /** [S2-T05] Lịch sử đơn giá của khoản thu, cũ nhất trước. */
    public List<FeePriceVersion> priceHistory(long feeId) {
        context.require(Permission.FEE_VIEW);
        return db.read(c -> prices.history(c, feeId));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
    // <<< [S2-T05] kết thúc

    // >>> [S2-T07] bắt đầu: sửa khoản thu: đổi đơn giá (phiên bản mới) và hạn nộp
    /**
     * [S2-T07] AC-US17-01: đổi đơn giá và/hoặc hạn nộp. Đổi đơn giá chỉ GHI THÊM một phiên bản đơn giá mới ([S2-T05]); các
     * phiên bản cũ không bị sửa nên khoản phải thu / thanh toán đã có không thay đổi. Đổi đơn giá cần thêm quyền PRICE_EDIT.
     * Khoản thu đã ngừng áp dụng không sửa được (hãy áp dụng lại trước).
     */
    public Fee update(long id, FeeUpdateForm form) {
        Session session = context.require(Permission.FEE_EDIT);
        return db.inTransaction(c -> {
            Fee current = fees.findByIdForUpdate(c, id).orElseThrow(FeeService::notFound);
            if (!current.isActive()) {
                throw new ValidationException(Map.of("fee",
                        "Khoản thu đã ngừng áp dụng, hãy áp dụng lại trước khi sửa."));
            }
            Errors errors = new Errors();
            LocalDate dueDate = InputParsers.requireDate(form.dueDateText(), "dueDate", "Hạn nộp", errors);
            BigDecimal newPrice = null;
            if (current.type() == FeeType.MANDATORY) {
                newPrice = requiredPrice(form.unitPriceText(), errors);
            } else if (!isBlank(form.unitPriceText())) {
                errors.add("unitPrice", "Khoản thu tự nguyện không có số tiền cố định, hãy để trống đơn giá.");
            }
            errors.throwIfAny();

            boolean priceChanged = newPrice != null && newPrice.compareTo(current.unitPrice()) != 0;
            boolean dueDateChanged = !dueDate.equals(current.dueDate());
            if (priceChanged) {
                context.require(Permission.PRICE_EDIT);
            }
            if (!priceChanged && !dueDateChanged) {
                return current;
            }
            BigDecimal storedPrice = priceChanged ? newPrice : current.unitPrice();
            fees.updatePriceAndDueDate(c, id, storedPrice, dueDate);
            if (priceChanged) {
                LocalDateTime effective = now();
                Optional<FeePriceVersion> latest = prices.latest(c, id);
                if (latest.isPresent() && latest.get().effectiveFrom().isAfter(effective)) {
                    effective = latest.get().effectiveFrom();  // không để phiên bản mới có hiệu lực sớm hơn phiên bản trước
                }
                prices.insert(c, id, newPrice, effective, session.username());
            }
            return new Fee(id, current.name(), current.type(), current.period(), current.calcBasis(), storedPrice,
                    dueDate, current.status());
        });
    }
    // <<< [S2-T07] kết thúc

    // >>> [S2-T07] bắt đầu: ngừng áp dụng / áp dụng lại khoản thu
    /** [S2-T07] Chuyển khoản thu sang ngừng áp dụng. Không xóa gì: khoản thu vẫn nằm trong lịch sử và báo cáo (AC-US17-03). */
    public Fee deactivate(long id) {
        return changeStatus(id, FeeStatus.INACTIVE);
    }

    /** [S2-T07] Áp dụng lại khoản thu đã ngừng (ĐỀ XUẤT, chờ PO: cho phép hoàn tác việc ngừng áp dụng). */
    public Fee reactivate(long id) {
        return changeStatus(id, FeeStatus.ACTIVE);
    }

    private Fee changeStatus(long id, FeeStatus status) {
        context.require(Permission.FEE_EDIT);
        return db.inTransaction(c -> {
            Fee current = fees.findByIdForUpdate(c, id).orElseThrow(FeeService::notFound);
            if (current.status() == status) {
                return current;
            }
            fees.updateStatus(c, id, status);
            return new Fee(id, current.name(), current.type(), current.period(), current.calcBasis(),
                    current.unitPrice(), current.dueDate(), status);
        });
    }
    // <<< [S2-T07] kết thúc

    // >>> [S2-T07] bắt đầu: xóa khoản thu, chặn khi đã được sử dụng
    /**
     * [S2-T07] AC-US17-02: xóa khoản thu CHƯA được sử dụng (cùng các phiên bản đơn giá của nó). Nếu bất kỳ {@link FeeUsageGate}
     * nào cho biết khoản thu đã được sử dụng, từ chối và chỉ dẫn chuyển sang trạng thái ngừng áp dụng.
     */
    public void delete(long id) {
        context.require(Permission.FEE_EDIT);
        db.inTransaction(c -> {
            Fee fee = fees.findByIdForUpdate(c, id).orElseThrow(FeeService::notFound);
            for (FeeUsageGate gate : usageGates) {
                if (gate.isUsed(c, id)) {
                    throw new ValidationException(Map.of("fee", "Khoản thu \"" + fee.name()
                            + "\" đã được sử dụng (đã có khoản phải thu hoặc thanh toán) nên không thể xóa. "
                            + "Hãy chuyển sang trạng thái ngừng áp dụng."));
                }
            }
            prices.deleteByFee(c, id);
            fees.delete(c, id);
            return null;
        });
    }
    // <<< [S2-T07] kết thúc
}
