package vn.bluemoon.model;

import java.time.LocalDate;

/** [S1-T41][S1-T43] Một đợt tạm trú / tạm vắng. */
// >>> [S1-T41] bắt đầu: thực thể một đợt tạm trú / tạm vắng (bảng temporary_periods)
public record TemporaryPeriod(long id, long residentId, PeriodType type, LocalDate startDate, LocalDate endDate,
                              String reason) {
                              // <<< [S1-T41] kết thúc

}
