package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Household;

/** [S1-T29] Test AC-US07 chi tiết hộ gia đình (logic ở [S1-T28]). */
class HouseholdDetailTest {

    // >>> [S1-T29] bắt đầu: test AC-US07 chi tiết hộ gia đình (kiểm tra logic của T28)
    private TestApp app;

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
    }

    @Test
    @DisplayName("AC-US07-01: chi tiết hộ có thông tin hộ và danh sách nhân khẩu kèm trạng thái")
    void ac_us07_01_detail_shows_household_and_residents_with_status() {
        Household household = app.household("A-101");
        app.resident(household.id(), "Nhân Khẩu Một");
        app.resident(household.id(), "Nhân Khẩu Hai");
        HouseholdDetail detail = app.ctx.households.getDetail(household.id());
        assertEquals("A-101", detail.household().apartmentNumber());
        assertEquals(2, detail.residents().size());
        assertEquals("Đang cư trú", detail.residents().get(0).status().toString());
    }

    @Test
    @DisplayName("AC-US07-02: hộ chưa có nhân khẩu trả về danh sách rỗng, không phải lỗi")
    void ac_us07_02_household_without_residents_gives_empty_list() {
        Household household = app.household("A-101");
        assertTrue(app.ctx.households.getDetail(household.id()).residents().isEmpty());
    }

    @Test
    @DisplayName("T28: hộ không tồn tại báo NotFound")
    void detail_of_missing_household_is_not_found() {
        assertThrows(NotFoundException.class, () -> app.ctx.households.getDetail(9999));
    }
    // <<< [S1-T29] kết thúc
}
