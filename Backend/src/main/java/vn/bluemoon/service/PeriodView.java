package vn.bluemoon.service;

import vn.bluemoon.model.PeriodStatus;
import vn.bluemoon.model.TemporaryPeriod;

/** [S1-T43] Một đợt tạm trú/vắng kèm tình trạng tại ngày xem (đã hết hạn được đánh dấu). */
public record PeriodView(TemporaryPeriod period, PeriodStatus status) {
}
