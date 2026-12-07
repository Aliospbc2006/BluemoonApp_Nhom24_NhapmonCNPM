package vn.bluemoon.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.bluemoon.dao.MovementDao;
import vn.bluemoon.dao.ResidentDao;
import vn.bluemoon.dao.TemporaryPeriodDao;
import vn.bluemoon.model.Movement;
import vn.bluemoon.model.Resident;
import vn.bluemoon.model.TemporaryPeriod;

/**
 * [S1-T28][S1-T39][S1-T43] Ghép nhân khẩu với biến động và tạm trú/vắng, tính trạng thái tại ngày {@code today}.
 * Tải theo hộ hoặc toàn bộ bằng vài truy vấn (không truy vấn lặp theo từng nhân khẩu).
 */
final class ResidentViewBuilder {

    // >>> [S1-T28] bắt đầu: thành phần đọc dữ liệu và hai cách tải: theo hộ, toàn bộ
    private final ResidentDao residents;
    private final MovementDao movements;
    private final TemporaryPeriodDao periods;

    ResidentViewBuilder(ResidentDao residents, MovementDao movements, TemporaryPeriodDao periods) {
        this.residents = residents;
        this.movements = movements;
        this.periods = periods;
    }

    List<ResidentView> forHousehold(Connection c, long householdId, LocalDate today) throws SQLException {
        return build(residents.findByHousehold(c, householdId), movements.findByHousehold(c, householdId),
                periods.findByHousehold(c, householdId), today);
    }

    List<ResidentView> forAll(Connection c, LocalDate today) throws SQLException {
        return build(residents.findAll(c), movements.findAll(c), periods.findAll(c), today);
    }
    // <<< [S1-T28] kết thúc

    // >>> [S1-T28] bắt đầu: ghép nhân khẩu với dữ liệu liên quan
    private static List<ResidentView> build(List<Resident> people, List<Movement> allMovements,
                                            List<TemporaryPeriod> allPeriods, LocalDate today) {
                                            // <<< [S1-T28] kết thúc
        // >>> [S1-T39] bắt đầu: nhóm biến động theo nhân khẩu
        Map<Long, List<Movement>> movementsBy = new HashMap<>();
        for (Movement m : allMovements) {
            movementsBy.computeIfAbsent(m.residentId(), k -> new ArrayList<>()).add(m);
        }
        // <<< [S1-T39] kết thúc
        // >>> [S1-T43] bắt đầu: nhóm đợt tạm trú / vắng theo nhân khẩu kèm trạng thái theo ngày
        Map<Long, List<PeriodView>> periodsBy = new HashMap<>();
        for (TemporaryPeriod p : allPeriods) {
            periodsBy.computeIfAbsent(p.residentId(), k -> new ArrayList<>()).add(new PeriodView(p, p.statusOn(today)));
        }
        // <<< [S1-T43] kết thúc
        // >>> [S1-T28][S1-T39] bắt đầu: dựng ResidentView với trạng thái cư trú tại ngày xem
        List<ResidentView> result = new ArrayList<>();
        for (Resident r : people) {
            List<Movement> ms = movementsBy.getOrDefault(r.id(), List.of());
            // <<< [S1-T28][S1-T39] kết thúc
            // >>> [S3-T26] bắt đầu: số giấy tờ trong MỌI danh sách nhân khẩu (nhân khẩu, chi tiết hộ, tìm kiếm) chỉ là bản che; số đầy đủ chỉ qua ResidentService.get
            result.add(new ResidentView(IdNumberMask.maskedCopy(r), ResidentStatusCalculator.statusOn(ms, today), ms,
                    periodsBy.getOrDefault(r.id(), List.of())));
            // <<< [S3-T26] kết thúc
            // >>> [S1-T28][S1-T39] bắt đầu: hết vòng lặp dựng ResidentView
        }
        return result;
    }
    // <<< [S1-T28][S1-T39] kết thúc
}
