package vn.bluemoon.service;

import java.util.List;

import vn.bluemoon.model.Movement;
import vn.bluemoon.model.PeriodStatus;
import vn.bluemoon.model.Resident;
import vn.bluemoon.model.ResidentStatus;

/** [S1-T28][S1-T39][S1-T43] Nhân khẩu kèm trạng thái cư trú tại ngày xem, lịch sử biến động và các đợt tạm trú/vắng. */
// >>> [S1-T28][S1-T39] bắt đầu: nhân khẩu kèm trạng thái cư trú và lịch sử biến động
public record ResidentView(Resident resident, ResidentStatus status, List<Movement> movements, List<PeriodView> periods) {
// <<< [S1-T28][S1-T39] kết thúc

    // >>> [S1-T43] bắt đầu: có đợt tạm trú / vắng đã hết hạn hay không
    public boolean hasExpiredPeriod() {
        return periods.stream().anyMatch(p -> p.status() == PeriodStatus.EXPIRED);
    }
    // <<< [S1-T43] kết thúc
}
