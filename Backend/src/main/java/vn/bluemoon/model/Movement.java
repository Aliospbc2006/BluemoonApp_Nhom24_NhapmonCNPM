package vn.bluemoon.model;

import java.time.LocalDate;

/** [S1-T37] Một biến động nhân khẩu với ngày hiệu lực. */
public record Movement(long id, long residentId, MovementType type, LocalDate effectiveDate, String note,
                       String recordedBy) {
}
