package vn.bluemoon.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import vn.bluemoon.dao.DuplicateKeyException;
import vn.bluemoon.dao.HouseholdDao;
import vn.bluemoon.dao.MovementDao;
import vn.bluemoon.dao.ResidentDao;
import vn.bluemoon.dao.TemporaryPeriodDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.Household;

/**
 * Nghiệp vụ hộ gia đình.
 * [S1-T20] create: kiểm tra dữ liệu, số căn hộ duy nhất, không lưu gì khi có lỗi (AC-US06).
 * [S1-T28] getDetail: tải hộ kèm danh sách nhân khẩu và trạng thái (AC-US07).
 * [S1-T31] update: sửa hộ, dữ liệu sai thì giữ nguyên bản gốc (AC-US08).
 * [S1-T47] Mọi thao tác kiểm tra quyền qua SessionContext.
 *
 * <p>[S1-T31] Ghi chú OQ-14 (đề xuất, chờ PO): thay đổi diện tích chỉ áp dụng cho các khoản phải thu phát sinh SAU
 * khi sửa; các khoản đã phát sinh giữ nguyên. Sprint 1 chưa có khoản thu nên chưa có mã xử lý ở đây; khi làm khoản
 * thu (Sprint 2) phải lưu diện tích tại thời điểm tính phí cho từng khoản.
 */
public final class HouseholdService {

    // >>> [S1-T20][S1-T28][S1-T31][S1-T47] bắt đầu: thành phần phụ thuộc và SessionContext dùng để kiểm tra quyền
    private final Database db;
    private final HouseholdDao households;
    private final ResidentViewBuilder views;
    private final SessionContext context;
    private final Clock clock;

    public HouseholdService(Database db, HouseholdDao households, ResidentDao residents, MovementDao movements,
                            TemporaryPeriodDao periods, SessionContext context, Clock clock) {
        this.db = db;
        this.households = households;
        this.views = new ResidentViewBuilder(residents, movements, periods);
        this.context = context;
        this.clock = clock;
    }
    // <<< [S1-T20][S1-T28][S1-T31][S1-T47] kết thúc

    // >>> [S1-T20] bắt đầu: thêm hộ gia đình, chuẩn hóa số căn hộ, báo trùng
    /** [S1-T20] Thêm hộ gia đình. Số căn hộ được chuẩn hóa thành chữ hoa để MySQL và H2 xử lý trùng giống nhau. */
    public Household create(HouseholdForm form) {
        context.require(Permission.HOUSEHOLD_EDIT);
        Household household = validate(0, form);
        try {
            long id = db.inTransaction(c -> households.insert(c, household));
            return new Household(id, household.apartmentNumber(), household.ownerName(), household.areaM2(),
                    household.contact());
        } catch (DuplicateKeyException e) {
            throw duplicate(household.apartmentNumber());
        }
    }
    // <<< [S1-T20] kết thúc

    // >>> [S1-T31] bắt đầu: sửa hộ gia đình, dữ liệu sai thì giữ nguyên bản gốc
    /** [S1-T31] Sửa hộ gia đình. */
    public Household update(long id, HouseholdForm form) {
        context.require(Permission.HOUSEHOLD_EDIT);
        Household household = validate(id, form);
        try {
            db.inTransaction(c -> {
                households.findById(c, id).orElseThrow(() -> new NotFoundException("Không tìm thấy hộ gia đình."));
                households.update(c, household);
                return null;
            });
            return household;
        } catch (DuplicateKeyException e) {
            throw duplicate(household.apartmentNumber());
        }
    }
    // <<< [S1-T31] kết thúc

    // >>> [S1-T47] bắt đầu: tìm kiếm và đọc một hộ, yêu cầu quyền xem
    /** Tìm theo số căn hộ hoặc tên chủ hộ; từ khóa rỗng trả về tất cả. Thủ quỹ được dùng (AC-US05). */
    public List<Household> search(String keyword) {
        context.require(Permission.HOUSEHOLD_VIEW);
        return db.read(c -> households.search(c, keyword == null ? "" : keyword));
    }

    public Household get(long id) {
        context.require(Permission.HOUSEHOLD_VIEW);
        return db.read(c -> households.findById(c, id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hộ gia đình.")));
    }
    // <<< [S1-T47] kết thúc

    // >>> [S1-T28] bắt đầu: chi tiết hộ kèm danh sách nhân khẩu
    /** [S1-T28] AC-US07: chi tiết hộ + nhân khẩu; hộ chưa có nhân khẩu trả về danh sách rỗng (không phải lỗi). */
    public HouseholdDetail getDetail(long id) {
        context.require(Permission.HOUSEHOLD_VIEW);
        LocalDate today = LocalDate.now(clock);
        return db.read(c -> {
            Household household = households.findById(c, id)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy hộ gia đình."));
            return new HouseholdDetail(household, views.forHousehold(c, id, today));
        });
    }
    // <<< [S1-T28] kết thúc

    // >>> [S1-T20][S1-T31] bắt đầu: báo trùng số căn hộ và kiểm tra dữ liệu form dùng chung cho thêm và sửa
    private static ValidationException duplicate(String apartment) {
        // <<< [S1-T20][S1-T31] kết thúc
        // >>> [S3-T33] bắt đầu: báo trùng số căn hộ kèm cách khắc phục (AC-US40-03, rà soát R-12)
        return new ValidationException(java.util.Map.of("apartmentNumber", "Căn hộ " + apartment + " đã tồn tại. Hãy nhập số căn hộ khác."));
        // <<< [S3-T33] kết thúc
        // >>> [S1-T20][S1-T31] bắt đầu: đóng hàm báo trùng
    }

    /** [S1-T20] Kiểm tra form; nếu có lỗi ném ValidationException (chưa ghi gì vào DB). */
    private static Household validate(long id, HouseholdForm form) {
        Errors errors = new Errors();
        String apartment = InputParsers.requireText(form.apartmentNumber(), "apartmentNumber", "Số căn hộ", 20, errors);
        String owner = InputParsers.requireText(form.ownerName(), "ownerName", "Tên chủ hộ", 100, errors);
        String contact = InputParsers.requireText(form.contact(), "contact", "Thông tin liên hệ", 100, errors);
        BigDecimal area = InputParsers.parseArea(form.areaText(), errors);
        errors.throwIfAny();
        return new Household(id, apartment.toUpperCase(Locale.ROOT), owner, area, contact);
    }
    // <<< [S1-T20][S1-T31] kết thúc
}
