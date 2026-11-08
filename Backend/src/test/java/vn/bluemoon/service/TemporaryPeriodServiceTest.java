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

    // >>> [S1-T44] bắt đầu: test AC-US14: lưu hợp lệ, ngày kết thúc trước ngày bắt đầu
    private TestApp app;
    private Household household;
    private Resident resident;

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
        household = app.household("A-101");
        resident = app.resident(household.id(), "Người A");
    }

    private ValidationException invalid(TemporaryPeriodForm form) {
        return assertThrows(ValidationException.class, () -> app.ctx.periods.record(resident.id(), form));
    }

    @Test
    @DisplayName("AC-US14-01: ghi tạm trú / tạm vắng hợp lệ thì lưu")
    void ac_us14_01_valid_period_saved() {
        app.ctx.periods.record(resident.id(),
                new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "01/11/2026", "30/11/2026", "Đi công tác"));
        app.ctx.periods.record(resident.id(),
                new TemporaryPeriodForm(PeriodType.TEMP_RESIDENCE, "05/11/2026", "05/11/2026", "Ở nhờ một ngày"));
        assertEquals(2, app.ctx.periods.list(resident.id()).size());
    }

    @Test
    @DisplayName("AC-US14-02: ngày kết thúc trước ngày bắt đầu bị từ chối và không lưu")
    void ac_us14_02_end_before_start_rejected() {
        ValidationException e = invalid(
                new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "10/11/2026", "09/11/2026", "Đi công tác"));
        assertTrue(e.fieldErrors().containsKey("endDate"));
        assertEquals(0, app.countRows("temporary_periods"));
    }
    // <<< [S1-T44] kết thúc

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

    // >>> [S1-T44] bắt đầu: test thiếu dữ liệu, hết hạn, hiện trong chi tiết hộ
    @Test
    @DisplayName("AC-US14-02: thiếu loại, ngày hoặc lý do bị từ chối theo từng trường")
    void ac_us14_02_required_fields() {
        assertTrue(invalid(new TemporaryPeriodForm(null, "01/11/2026", "02/11/2026", "x")).fieldErrors().containsKey("type"));
        assertTrue(invalid(new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "", "02/11/2026", "x")).fieldErrors().containsKey("startDate"));
        assertTrue(invalid(new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "01/11/2026", "", "x")).fieldErrors().containsKey("endDate"));
        assertTrue(invalid(new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "01/11/2026", "02/11/2026", " ")).fieldErrors().containsKey("reason"));
        assertTrue(invalid(new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "31/02/2026", "02/11/2026", "x")).fieldErrors().containsKey("startDate"));
    }

    @Test
    @DisplayName("AC-US14-03: đợt đã quá ngày kết thúc được đánh dấu Đã hết hạn; kết thúc hôm nay vẫn còn hiệu lực")
    void ac_us14_03_expired_periods_are_flagged() {
        app.ctx.periods.record(resident.id(), new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "01/10/2026", "02/11/2026", "Hết hôm qua"));
        app.ctx.periods.record(resident.id(), new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "01/10/2026", "03/11/2026", "Hết hôm nay"));
        app.ctx.periods.record(resident.id(), new TemporaryPeriodForm(PeriodType.TEMP_RESIDENCE, "04/11/2026", "30/11/2026", "Chưa bắt đầu"));

        var list = app.ctx.periods.list(resident.id());
        assertEquals(PeriodStatus.EXPIRED, list.get(0).status());
        assertEquals(PeriodStatus.ACTIVE, list.get(1).status());
        assertEquals(PeriodStatus.UPCOMING, list.get(2).status());
    }

    @Test
    @DisplayName("AC-US14-03: đợt hết hạn hiện trong chi tiết hộ, và đổi tình trạng khi thời gian trôi qua")
    void ac_us14_03_expiry_visible_in_household_detail_and_changes_over_time() {
        app.ctx.periods.record(resident.id(), new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "01/11/2026", "05/11/2026", "Đi công tác"));
        assertFalse(app.ctx.households.getDetail(household.id()).residents().get(0).hasExpiredPeriod());
        app.clock.advanceDays(3);
        assertTrue(app.ctx.households.getDetail(household.id()).residents().get(0).hasExpiredPeriod());
    }
    // <<< [S1-T44] kết thúc

    // >>> [S1-T43] bắt đầu: test nhân khẩu không tồn tại
    @Test
    @DisplayName("T43: nhân khẩu không tồn tại báo NotFound")
    void missing_resident_is_not_found() {
        assertThrows(NotFoundException.class, () -> app.ctx.periods.record(9999,
                new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "01/11/2026", "02/11/2026", "x")));
    }
    // <<< [S1-T43] kết thúc
}
