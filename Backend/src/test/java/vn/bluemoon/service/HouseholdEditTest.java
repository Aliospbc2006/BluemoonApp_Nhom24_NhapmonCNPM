package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Household;

/** [S1-T32] Test AC-US08 sửa hộ gia đình (logic ở [S1-T31]). */
class HouseholdEditTest {

    // >>> [S1-T32] bắt đầu: test AC-US08 sửa hộ gia đình (kiểm tra logic của T31)
    private TestApp app;

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
    }

    @Test
    @DisplayName("AC-US08-01: sửa hợp lệ thì lưu thay đổi")
    void ac_us08_01_valid_edit_is_saved() {
        Household household = app.household("A-101");
        app.ctx.households.update(household.id(), new HouseholdForm("A-101", "Chủ Mới", "80", "0911111111"));
        Household reloaded = app.ctx.households.get(household.id());
        assertEquals("Chủ Mới", reloaded.ownerName());
        assertEquals(new BigDecimal("80.00"), reloaded.areaM2());
    }

    @Test
    @DisplayName("AC-US08-02: sửa không hợp lệ thì giữ nguyên dữ liệu gốc")
    void ac_us08_02_invalid_edit_keeps_original() {
        Household household = app.household("A-101");
        assertThrows(ValidationException.class,
                () -> app.ctx.households.update(household.id(), new HouseholdForm("A-101", "Chủ Mới", "-3", "0911")));
        assertEquals(household, app.ctx.households.get(household.id()));
    }

    @Test
    @DisplayName("AC-US08-02: đổi sang số căn hộ đã có ở hộ khác bị từ chối, dữ liệu gốc giữ nguyên")
    void ac_us08_02_changing_to_existing_apartment_rejected() {
        Household first = app.household("A-101");
        app.household("A-102");
        ValidationException e = assertThrows(ValidationException.class,
                () -> app.ctx.households.update(first.id(), new HouseholdForm("A-102", "Chủ", "70", "0900")));
        assertTrue(e.fieldErrors().get("apartmentNumber").contains("A-102"));
        assertEquals("A-101", app.ctx.households.get(first.id()).apartmentNumber());
    }

    @Test
    @DisplayName("AC-US08: giữ nguyên số căn hộ của chính mình khi sửa không bị coi là trùng")
    void editing_keeps_own_apartment_number() {
        Household household = app.household("A-101");
        app.ctx.households.update(household.id(), new HouseholdForm("A-101", "Chủ", "70", "0900"));
        assertEquals(1, app.countRows("households"));
    }

    @Test
    @DisplayName("T31: sửa hộ không tồn tại báo NotFound")
    void editing_missing_household_is_not_found() {
        assertThrows(NotFoundException.class,
                () -> app.ctx.households.update(9999, TestApp.householdForm("A-1")));
    }
    // <<< [S1-T32] kết thúc
}
