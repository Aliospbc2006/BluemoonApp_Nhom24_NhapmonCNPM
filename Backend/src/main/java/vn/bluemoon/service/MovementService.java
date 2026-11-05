package vn.bluemoon.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import vn.bluemoon.dao.HouseholdDao;
import vn.bluemoon.dao.MovementDao;
import vn.bluemoon.dao.ResidentDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.Movement;
import vn.bluemoon.model.MovementType;
import vn.bluemoon.model.Resident;

/**
 * Biến động nhân khẩu (AC-US12).
 * [S1-T39] record / recordArrival: lưu biến động; trạng thái cư trú được suy ra theo ngày hiệu lực
 * ({@link ResidentStatusCalculator}), nên biến động ghi cho ngày tương lai chưa đổi trạng thái hôm nay.
 * Ngày hiệu lực bắt buộc. Không xóa hay sửa biến động. Quy tắc loại biến động: đề xuất, chờ PO xác nhận (OQ-13, [S1-T36]).
 */
public final class MovementService {

    // >>> [S1-T39] bắt đầu: thành phần phụ thuộc của dịch vụ biến động
    private final Database db;
    private final ResidentDao residents;
    private final HouseholdDao households;
    private final MovementDao movements;
    private final SessionContext context;
    private final Clock clock;

    public MovementService(Database db, ResidentDao residents, HouseholdDao households, MovementDao movements,
                           SessionContext context, Clock clock) {
        this.db = db;
        this.residents = residents;
        this.households = households;
        this.movements = movements;
        this.context = context;
        this.clock = clock;
    }
    // <<< [S1-T39] kết thúc

    // >>> [S1-T39] bắt đầu: ghi biến động cho nhân khẩu đã có
    /** [S1-T39] Ghi biến động cho nhân khẩu đã có (chuyển đi, mất, hoặc chuyển đến lại). */
    public Movement record(long residentId, MovementForm form) {
        Session session = context.require(Permission.MOVEMENT_RECORD);
        Errors errors = new Errors();
        return db.inTransaction(c -> {
            Resident resident = residents.findById(c, residentId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu."));
            Movement movement = validate(resident.dateOfBirth(), form, session.username(), LocalDate.now(clock), errors);
            errors.throwIfAny();
            List<Movement> history = movements.findByResident(c, residentId);
            // "Sinh" chỉ là biến động đầu tiên của người mới, nên chỉ ghi qua recordArrival.
            if (movement.type() == MovementType.BIRTH) {
                errors.add("type", "\"" + MovementType.BIRTH + "\" chỉ dùng khi thêm người mới bằng chức năng Chuyển đến / sinh.");
                errors.throwIfAny();
            }
            // Nhân khẩu thêm trực tiếp ở US-10 (chưa có biến động nào) vốn đã cư trú, nên không ghi chuyển đến/sinh được.
            if (history.isEmpty() && movement.type().joins()) {
                errors.add("type", "Nhân khẩu đang cư trú nên không thể ghi \"" + movement.type() + "\".");
                errors.throwIfAny();
            }
            checkSequence(history, residentId, movement, errors);
            long id = movements.insert(c, new Movement(0, residentId, movement.type(), movement.effectiveDate(),
                    movement.note(), movement.recordedBy()));
            return new Movement(id, residentId, movement.type(), movement.effectiveDate(), movement.note(),
                    movement.recordedBy());
        });
    }
    // <<< [S1-T39] kết thúc

    // >>> [S1-T39] bắt đầu: thêm người mới bằng chuyển đến / sinh trong một giao dịch
    /**
     * [S1-T39] Thêm người mới vào hộ bằng biến động chuyển đến hoặc sinh: tạo nhân khẩu và biến động trong MỘT giao dịch.
     */
    public Resident recordArrival(long householdId, ResidentForm residentForm, MovementForm movementForm) {
        Session session = context.require(Permission.MOVEMENT_RECORD);
        context.require(Permission.RESIDENT_EDIT);
        Errors errors = new Errors();
        LocalDate today = LocalDate.now(clock);
        Resident candidate = ResidentValidator.validate(0, householdId, residentForm, today, errors);
        if (movementForm.type() != null && !movementForm.type().joins()) {
            errors.add("type", "Khi thêm người mới chỉ chọn \"" + MovementType.ARRIVE + "\" hoặc \""
                    + MovementType.BIRTH + "\".");
        }
        Movement movement = validate(candidate == null ? null : candidate.dateOfBirth(), movementForm,
                session.username(), today, errors);
        errors.throwIfAny();
        return db.inTransaction(c -> {
            households.findById(c, householdId).orElseThrow(() -> new NotFoundException("Không tìm thấy hộ gia đình."));
            long residentId = residents.insert(c, candidate);
            movements.insert(c, new Movement(0, residentId, movement.type(), movement.effectiveDate(),
                    movement.note(), movement.recordedBy()));
            return new Resident(residentId, householdId, candidate.fullName(), candidate.dateOfBirth(),
                    candidate.gender(), candidate.relationToOwner(), candidate.idNumber());
        });
    }
    // <<< [S1-T39] kết thúc

    // >>> [S1-T39] bắt đầu: lịch sử biến động của nhân khẩu
    /** Lịch sử biến động của nhân khẩu theo ngày hiệu lực. */
    public List<Movement> history(long residentId) {
        context.require(Permission.RESIDENT_VIEW);
        return db.read(c -> movements.findByResident(c, residentId));
    }
    // <<< [S1-T39] kết thúc

    // >>> [S1-T36][S1-T39] bắt đầu: kiểm tra form biến động theo quy tắc loại biến động (chờ PO)
    /** Kiểm tra form biến động. {@code birthDate} có thể null nếu form nhân khẩu đã báo lỗi. Trả về null nếu thiếu dữ liệu. */
    private static Movement validate(LocalDate birthDate, MovementForm form, String recordedBy, LocalDate today,
                                     Errors errors) {
        if (form.type() == null) {
            errors.add("type", "Vui lòng chọn loại biến động.");
        }
        LocalDate date = InputParsers.requireDate(form.effectiveDateText(), "effectiveDate", "Ngày hiệu lực", errors);
        if (date != null && birthDate != null && date.isBefore(birthDate)) {
            errors.add("effectiveDate", "Ngày hiệu lực không được trước ngày sinh của nhân khẩu.");
        }
        // Mất là sự việc đã xảy ra nên không ghi cho ngày tương lai (chuyển đến/đi thì được hẹn trước).
        if (date != null && form.type() == MovementType.DEATH && date.isAfter(today)) {
            errors.add("effectiveDate", "Ngày mất không được ở tương lai.");
        }
        String note = form.note() == null ? "" : form.note().trim();
        if (note.length() > 255) {
            errors.add("note", "Ghi chú không được dài quá 255 ký tự.");
        }
        if (form.type() == null || date == null) {
            return null;
        }
        return new Movement(0, 0, form.type(), date, note.isEmpty() ? null : note, recordedBy);
    }
    // <<< [S1-T36][S1-T39] kết thúc

    // >>> [S1-T36][S1-T39] bắt đầu: kiểm tra thứ tự chuỗi biến động
    /** [S1-T39] Chuỗi biến động sau khi thêm phải hợp lệ về thứ tự thời gian. */
    private static void checkSequence(List<Movement> existing, long residentId, Movement added, Errors errors) {
        // Trạng thái ban đầu của nhân khẩu do biến động ĐẦU TIÊN quyết định (chuyển đến => chưa ở; còn lại => đang ở),
        // nên không cho ghi lùi trước mốc đó theo cách làm đảo trạng thái ban đầu.
        Movement first = existing.stream()
                .min(Comparator.comparing(Movement::effectiveDate).thenComparingLong(Movement::id)).orElse(null);
        if (first != null && added.effectiveDate().isBefore(first.effectiveDate())
                && (first.type().joins() || added.type().joins())) {
            errors.add("effectiveDate", "Ngày hiệu lực không được trước biến động đầu tiên của nhân khẩu ("
                    + InputParsers.format(first.effectiveDate()) + ").");
            errors.throwIfAny();
        }
        List<Movement> all = new ArrayList<>(existing);
        // Mã lớn nhất để khi trùng ngày, biến động mới được xếp sau các biến động cũ.
        all.add(new Movement(Long.MAX_VALUE, residentId, added.type(), added.effectiveDate(), added.note(),
                added.recordedBy()));
        ResidentStatusCalculator.findViolation(all).ifPresent(message -> errors.add("type", message));
        errors.throwIfAny();
    }
    // <<< [S1-T36][S1-T39] kết thúc
}
