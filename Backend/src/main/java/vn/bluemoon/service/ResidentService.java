package vn.bluemoon.service;

import java.sql.Connection;
import java.sql.SQLException;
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
import vn.bluemoon.model.Movement;
import vn.bluemoon.model.Resident;
import vn.bluemoon.model.TemporaryPeriod;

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

    // >>> [S3-T39] bắt đầu: hai DAO đọc biến động và tạm trú / tạm vắng để chặn sửa ngày sinh sau các ngày đã ghi (L-01)
    private final MovementDao movements;
    private final TemporaryPeriodDao periods;
    // <<< [S3-T39] kết thúc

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
        // >>> [S3-T39] bắt đầu: giữ hai DAO cho kiểm tra ngày sinh khi sửa (L-01)
        this.movements = movements;
        this.periods = periods;
        // <<< [S3-T39] kết thúc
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
            // <<< [S1-T34] kết thúc
            // >>> [S3-T27] bắt đầu: form mang đúng bản che của số đang lưu (người không có ID_VIEW_FULL chỉ thấy bản che) thì giữ nguyên số đang lưu, không báo sai định dạng
            Resident updated = ResidentValidator.validate(residentId, existing.householdId(), keepStoredIdNumber(existing, form), today, errors);
            // <<< [S3-T27] kết thúc
            // >>> [S3-T39] bắt đầu: ngày sinh mới không được sau ngày hiệu lực của biến động hoặc ngày bắt đầu tạm trú / tạm vắng đã ghi (L-01), đọc trong cùng giao dịch
            rejectBirthDateAfterRecordedDates(c, residentId, InputParsers.parseDate(form.dateOfBirthText()).orElse(null), errors);
            // <<< [S3-T39] kết thúc
            // >>> [S1-T34] bắt đầu: hết phần kiểm tra và lưu khi sửa nhân khẩu
            errors.throwIfAny();
            residents.update(c, updated);
            return updated;
        });
    }
    // <<< [S1-T34] kết thúc

    // >>> [S3-T27] bắt đầu: hàm phụ của update: số giấy tờ trong form chính là bản che của số đang lưu thì dùng số đang lưu
    private static ResidentForm keepStoredIdNumber(Resident existing, ResidentForm form) {
        String typed = form.idNumber() == null ? "" : form.idNumber().strip();
        if (existing.idNumber() == null || typed.isEmpty() || !typed.equals(IdNumberMask.mask(existing.idNumber()))) {
            return form;
        }
        return new ResidentForm(form.fullName(), form.dateOfBirthText(), form.gender(), form.relationToOwner(), existing.idNumber());
    }
    // <<< [S3-T27] kết thúc

    // >>> [S3-T39] bắt đầu: hàm phụ của update: chặn ngày sinh sau ngày đã ghi của biến động / tạm trú / tạm vắng (L-01)
    /**
     * Ngày sinh mới (đọc từ form, null nếu thiếu hoặc sai định dạng) không được SAU ngày hiệu lực của một biến động hoặc SAU ngày bắt đầu của một đợt tạm trú / tạm vắng
     * đã ghi, vì các ngày đó vốn bị chặn trước ngày sinh khi ghi. Lỗi gắn vào trường {@code dateOfBirth} và nêu ngày cản; dữ liệu cũ giữ nguyên (lỗi thì không lưu).
     */
    private void rejectBirthDateAfterRecordedDates(Connection c, long residentId, LocalDate birth, Errors errors) throws SQLException {
        if (birth == null) {
            return;  // thiếu hoặc sai định dạng: lỗi đó đã được ResidentValidator báo
        }
        for (Movement m : movements.findByResident(c, residentId)) {
            if (birth.isAfter(m.effectiveDate())) {
                errors.add("dateOfBirth", "Ngày sinh không được sau ngày hiệu lực " + InputParsers.format(m.effectiveDate())
                        + " của biến động \"" + m.type() + "\" đã ghi.");
                return;
            }
        }
        for (TemporaryPeriod p : periods.findByResident(c, residentId)) {
            if (birth.isAfter(p.startDate())) {
                errors.add("dateOfBirth", "Ngày sinh không được sau ngày bắt đầu " + InputParsers.format(p.startDate())
                        + " của đợt " + p.type().toString().toLowerCase(Locale.ROOT) + " đã ghi.");
                return;
            }
        }
    }
    // <<< [S3-T39] kết thúc

    // >>> [S3-T27] bắt đầu: hồ sơ một nhân khẩu: số giấy tờ ĐẦY ĐỦ chỉ cho vai trò có ID_VIEW_FULL, vai trò khác nhận bản che (AC-US35-02, AC-US35-03)
    /**
     * Hồ sơ một nhân khẩu (cần RESIDENT_VIEW). Người có quyền ID_VIEW_FULL (Quản trị) nhận số giấy tờ đầy đủ; người khác (Thủ quỹ) chỉ nhận bản che
     * ({@link IdNumberMask}), kiểm tra ở đây nên gọi thẳng service cũng không lấy được số đầy đủ. Danh sách (listAll, listByHousehold, chi tiết hộ, tìm kiếm) luôn là bản che.
     */
    public Resident get(long residentId) {
        Session session = context.require(Permission.RESIDENT_VIEW);
        Resident resident = db.read(c -> residents.findById(c, residentId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu.")));
        return session.can(Permission.ID_VIEW_FULL) ? resident : IdNumberMask.maskedCopy(resident);
    }
    // <<< [S3-T27] kết thúc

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
