package vn.bluemoon.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import vn.bluemoon.dao.ResidentDao;
import vn.bluemoon.dao.TemporaryPeriodDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.TemporaryPeriod;

/**
 * Tạm trú / tạm vắng (AC-US14).
 * [S1-T43] record: kiểm tra loại, ngày bắt đầu, ngày kết thúc, lý do; ngày kết thúc trước ngày bắt đầu bị từ chối.
 * list: đánh dấu "Đã hết hạn" khi ngày kết thúc đã qua so với hôm nay (theo Clock).
 */
public final class TemporaryPeriodService {

    private final Database db;
    private final ResidentDao residents;
    private final TemporaryPeriodDao periods;
    private final SessionContext context;
    private final Clock clock;

    public TemporaryPeriodService(Database db, ResidentDao residents, TemporaryPeriodDao periods,
                                  SessionContext context, Clock clock) {
        this.db = db;
        this.residents = residents;
        this.periods = periods;
        this.context = context;
        this.clock = clock;
    }

    /** [S1-T43] Lưu một đợt tạm trú / tạm vắng. */
    public TemporaryPeriod record(long residentId, TemporaryPeriodForm form) {
        context.require(Permission.TEMP_PERIOD_RECORD);
        Errors errors = new Errors();
        if (form.type() == null) {
            errors.add("type", "Vui lòng chọn loại (tạm trú hoặc tạm vắng).");
        }
        LocalDate start = InputParsers.requireDate(form.startDateText(), "startDate", "Ngày bắt đầu", errors);
        LocalDate end = InputParsers.requireDate(form.endDateText(), "endDate", "Ngày kết thúc", errors);
        if (start != null && end != null && end.isBefore(start)) {
            errors.add("endDate", "Ngày kết thúc không được trước ngày bắt đầu.");
        }
        String reason = InputParsers.requireText(form.reason(), "reason", "Lý do", 255, errors);
        errors.throwIfAny();
        return db.inTransaction(c -> {
            var resident = residents.findById(c, residentId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu."));
            if (start.isBefore(resident.dateOfBirth())) {
                errors.add("startDate", "Ngày bắt đầu không được trước ngày sinh của nhân khẩu.");
                errors.throwIfAny();
            }
            TemporaryPeriod period = new TemporaryPeriod(0, residentId, form.type(), start, end, reason);
            long id = periods.insert(c, period);
            return new TemporaryPeriod(id, residentId, period.type(), start, end, reason);
        });
    }

    /** [S1-T43] Các đợt tạm trú/vắng của nhân khẩu, kèm tình trạng tại hôm nay. */
    public List<PeriodView> list(long residentId) {
        context.require(Permission.RESIDENT_VIEW);
        LocalDate today = LocalDate.now(clock);
        return db.read(c -> periods.findByResident(c, residentId).stream()
                .map(p -> new PeriodView(p, p.statusOn(today)))
                .toList());
    }
}
