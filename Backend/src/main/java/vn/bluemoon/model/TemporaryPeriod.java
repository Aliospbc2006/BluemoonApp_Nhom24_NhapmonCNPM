package vn.bluemoon.model;

import java.time.LocalDate;

/** [S1-T41][S1-T43] Một đợt tạm trú / tạm vắng. */
// >>> [S1-T41] bắt đầu: thực thể một đợt tạm trú / tạm vắng (bảng temporary_periods)
public record TemporaryPeriod(long id, long residentId, PeriodType type, LocalDate startDate, LocalDate endDate,
                              String reason) {
                              // <<< [S1-T41] kết thúc

    // >>> [S1-T43] bắt đầu: statusOn: sắp tới / đang hiệu lực / đã hết hạn theo ngày hôm nay
    /** [S1-T43] Đã hết hạn khi ngày kết thúc đã qua so với {@code today}. */
    public PeriodStatus statusOn(LocalDate today) {
        if (endDate.isBefore(today)) {
            return PeriodStatus.EXPIRED;
        }
        if (startDate.isAfter(today)) {
            return PeriodStatus.UPCOMING;
        }
        return PeriodStatus.ACTIVE;
    }
    // <<< [S1-T43] kết thúc
}
