package vn.bluemoon.service;

import vn.bluemoon.model.PeriodType;

/** [S1-T42] Dữ liệu form tạm trú / tạm vắng. */
public record TemporaryPeriodForm(PeriodType type, String startDateText, String endDateText, String reason) {
}
