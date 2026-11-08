package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.PeriodStatus;
import vn.bluemoon.model.PeriodType;
import vn.bluemoon.model.Resident;

/** [S1-T44] Test AC-US14 tạm trú / tạm vắng (logic ở [S1-T43]). Hôm nay (đồng hồ giả) = 03/11/2026. */
class TemporaryPeriodServiceTest {


    // >>> [S1-T43] bắt đầu: test ngày bắt đầu không trước ngày sinh
    @Test
    @DisplayName("T43: ngày bắt đầu không được trước ngày sinh của nhân khẩu")
    void period_cannot_start_before_birth() {
        ValidationException e = invalid(
                new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "01/01/1980", "01/01/2027", "Đi xa"));
        assertTrue(e.fieldErrors().containsKey("startDate")); // người này sinh 15/05/1990
        assertEquals(0, app.countRows("temporary_periods"));
    }
    // <<< [S1-T43] kết thúc


    // >>> [S1-T43] bắt đầu: test nhân khẩu không tồn tại
    @Test
    @DisplayName("T43: nhân khẩu không tồn tại báo NotFound")
    void missing_resident_is_not_found() {
        assertThrows(NotFoundException.class, () -> app.ctx.periods.record(9999,
                new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "01/11/2026", "02/11/2026", "x")));
    }
    // <<< [S1-T43] kết thúc
}
