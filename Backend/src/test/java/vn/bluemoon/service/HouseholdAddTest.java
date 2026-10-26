package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Household;

/** [S1-T21] Test AC-US06 thêm hộ gia đình (logic ở [S1-T20]). */
class HouseholdAddTest {

    // >>> [S1-T21] bắt đầu: test AC-US06 thêm hộ gia đình (kiểm tra logic của T20)
    private TestApp app;

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
    }

    private ValidationException invalid(HouseholdForm form) {
        return assertThrows(ValidationException.class, () -> app.ctx.households.create(form));
    }

    @Test
    @DisplayName("AC-US06-01: thêm hộ hợp lệ thì lưu và tìm thấy")
    void ac_us06_01_valid_household_is_saved() {
        Household saved = app.ctx.households.create(new HouseholdForm(" a-101 ", "Nguyễn Văn Test", "75.5", "0900000001"));
        assertTrue(saved.id() > 0);
        assertEquals("A-101", saved.apartmentNumber());
        assertEquals(new BigDecimal("75.50"), saved.areaM2());
        assertEquals(1, app.ctx.households.search("a-101").size());
    }

    @Test
    @DisplayName("AC-US06-02: trùng số căn hộ thì báo lỗi nêu rõ số căn hộ và không lưu thêm")
    void ac_us06_02_duplicate_apartment_rejected_naming_the_number() {
        app.household("A-101");
        ValidationException e = invalid(new HouseholdForm("a-101", "Người Khác", "50", "0900000002"));
        assertTrue(e.fieldErrors().get("apartmentNumber").contains("A-101"));
        assertEquals(1, app.countRows("households"));
    }

    @Test
    @DisplayName("AC-US06-03: thiếu trường bắt buộc, diện tích rỗng/0/âm/không phải số thì không lưu và báo lỗi đúng trường")
    void ac_us06_03_invalid_input_saves_nothing_with_field_messages() {
        assertTrue(invalid(new HouseholdForm("", "Chủ", "50", "0900")).fieldErrors().containsKey("apartmentNumber"));
        assertTrue(invalid(new HouseholdForm("A-1", "", "50", "0900")).fieldErrors().containsKey("ownerName"));
        assertTrue(invalid(new HouseholdForm("A-1", "Chủ", "50", "")).fieldErrors().containsKey("contact"));
        for (String badArea : List.of("", "   ", "0", "0.00", "-5", "abc", "1e3", "12.345", "99999", "1.2.3", "5 m2")) {
            ValidationException e = invalid(new HouseholdForm("A-1", "Chủ", badArea, "0900"));
            assertTrue(e.fieldErrors().containsKey("area"), "Diện tích '" + badArea + "' phải bị từ chối");
            assertEquals(1, e.fieldErrors().size(), "Chỉ trường diện tích sai");
        }
        assertEquals(0, app.countRows("households"));
    }

    @Test
    @DisplayName("AC-US06-03: nhiều trường sai cùng lúc được báo đồng thời")
    void ac_us06_03_all_errors_reported_together() {
        ValidationException e = invalid(new HouseholdForm("", "", "x", ""));
        assertEquals(4, e.fieldErrors().size());
    }

    @Test
    @DisplayName("T20: chấp nhận dấu phẩy thập phân kiểu Việt Nam")
    void comma_decimal_is_accepted() {
        assertEquals(new BigDecimal("75.50"),
                app.ctx.households.create(new HouseholdForm("A-1", "Chủ", "75,5", "0900")).areaM2());
    }

    @Test
    @DisplayName("T20: tìm kiếm theo số căn hộ hoặc chủ hộ, ký tự % không khớp mọi thứ")
    void search_matches_apartment_or_owner_and_escapes_wildcards() {
        app.ctx.households.create(new HouseholdForm("A-101", "Nguyễn Văn An", "70", "0900"));
        app.ctx.households.create(new HouseholdForm("B-202", "Trần Thị Bình", "60", "0900"));
        assertEquals(2, app.ctx.households.search("").size());
        assertEquals(1, app.ctx.households.search("bình").size());
        assertEquals(1, app.ctx.households.search("b-2").size());
        assertEquals(0, app.ctx.households.search("%").size());
        assertEquals(0, app.ctx.households.search("_").size());
    }
    // <<< [S1-T21] kết thúc
}
