package vn.bluemoon.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import vn.bluemoon.dao.HouseholdDao;
import vn.bluemoon.dao.MovementDao;
import vn.bluemoon.dao.ResidentDao;
import vn.bluemoon.dao.TemporaryPeriodDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.Resident;

/**
 * Nghiệp vụ nhân khẩu.
 * [S1-T24] add: kiểm tra và lưu nhân khẩu vào một hộ (AC-US10).
 * [S1-T34] update: sửa thông tin nhân khẩu (AC-US11). Cố ý KHÔNG có hàm xóa: nhân khẩu rời đi chỉ qua biến động
 * (AC-US11-03), vẫn nằm trong lịch sử.
 * [S1-T47] Kiểm tra quyền qua SessionContext.
 */
public final class ResidentService {

    // >>> [S1-T24][S1-T34][S1-T47] bắt đầu: thành phần phụ thuộc và SessionContext dùng để kiểm tra quyền
    private final Database db;
    private final ResidentDao residents;
    private final HouseholdDao households;
    private final ResidentViewBuilder views;
    private final SessionContext context;
    private final Clock clock;
    // <<< [S1-T24][S1-T34][S1-T47] kết thúc


    // >>> [S1-T24][S1-T34][S1-T47] bắt đầu: hàm khởi tạo
    public ResidentService(Database db, ResidentDao residents, HouseholdDao households, MovementDao movements,
                           TemporaryPeriodDao periods, SessionContext context, Clock clock) {
        this.db = db;
        this.residents = residents;
        this.households = households;
        this.views = new ResidentViewBuilder(residents, movements, periods);
        this.context = context;
        this.clock = clock;
        // <<< [S1-T24][S1-T34][S1-T47] kết thúc
        // >>> [S1-T24][S1-T34][S1-T47] bắt đầu: hết hàm khởi tạo
    }
    // <<< [S1-T24][S1-T34][S1-T47] kết thúc

    // >>> [S1-T24] bắt đầu: thêm nhân khẩu vào hộ
    /** [S1-T24] Thêm nhân khẩu vào hộ. */
    public Resident add(long householdId, ResidentForm form) {
        context.require(Permission.RESIDENT_EDIT);
        Errors errors = new Errors();
        Resident candidate = ResidentValidator.validate(0, householdId, form, LocalDate.now(clock), errors);
        errors.throwIfAny();
        return db.inTransaction(c -> {
            households.findById(c, householdId).orElseThrow(() -> new NotFoundException("Không tìm thấy hộ gia đình."));
            long id = residents.insert(c, candidate);
            return new Resident(id, householdId, candidate.fullName(), candidate.dateOfBirth(), candidate.gender(),
                    candidate.relationToOwner(), candidate.idNumber());
        });
    }
    // <<< [S1-T24] kết thúc

    // >>> [S1-T34] bắt đầu: sửa nhân khẩu (không có hàm xóa)
    /** [S1-T34] Sửa nhân khẩu. Dữ liệu sai thì giữ nguyên bản gốc. Không đổi hộ, không đổi trạng thái cư trú. */
    public Resident update(long residentId, ResidentForm form) {
        context.require(Permission.RESIDENT_EDIT);
        Errors errors = new Errors();
        LocalDate today = LocalDate.now(clock);
        return db.inTransaction(c -> {
            Resident existing = residents.findById(c, residentId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu."));
            Resident updated = ResidentValidator.validate(residentId, existing.householdId(), form, today, errors);
            // <<< [S1-T34] kết thúc
            // >>> [S1-T34] bắt đầu: hết phần kiểm tra và lưu khi sửa nhân khẩu
            errors.throwIfAny();
            residents.update(c, updated);
            return updated;
        });
    }
    // <<< [S1-T34] kết thúc

    // >>> [S1-T47] bắt đầu: đọc một nhân khẩu, yêu cầu quyền xem


    public Resident get(long residentId) {
        context.require(Permission.RESIDENT_VIEW);
        return db.read(c -> residents.findById(c, residentId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu.")));
    }
    // <<< [S1-T47] kết thúc

    // >>> [S1-T28] bắt đầu: nhân khẩu của một hộ kèm trạng thái, biến động, tạm trú/vắng
    /** [S1-T28] Nhân khẩu của một hộ kèm trạng thái, biến động và tạm trú/vắng. */
    public List<ResidentView> listByHousehold(long householdId) {
        context.require(Permission.RESIDENT_VIEW);
        LocalDate today = LocalDate.now(clock);
        return db.read(c -> views.forHousehold(c, householdId, today));
    }
    // <<< [S1-T28] kết thúc

    // >>> [S1-T48] bắt đầu: danh sách nhân khẩu toàn hệ thống, lọc theo họ tên hoặc số căn hộ
    /** [S1-T48] Danh sách nhân khẩu toàn hệ thống; lọc theo họ tên hoặc số căn hộ nếu có từ khóa. */
    public List<ResidentRow> listAll(String keyword) {
        context.require(Permission.RESIDENT_VIEW);
        LocalDate today = LocalDate.now(clock);
        String needle = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        return db.read(c -> {
            Map<Long, String> apartments = new HashMap<>();
            for (Household h : households.search(c, "")) {
                apartments.put(h.id(), h.apartmentNumber());
            }
            return views.forAll(c, today).stream()
                    .map(v -> new ResidentRow(v, apartments.getOrDefault(v.resident().householdId(), "")))
                    .filter(r -> needle.isEmpty()
                            || r.view().resident().fullName().toLowerCase(Locale.ROOT).contains(needle)
                            || r.apartmentNumber().toLowerCase(Locale.ROOT).contains(needle))
                    .toList();
        });
    }
    // <<< [S1-T48] kết thúc
}
