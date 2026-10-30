package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Gender;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.Resident;

/** [S1-T25] Test AC-US10 thêm nhân khẩu (logic ở [S1-T24]). */
class ResidentAddTest {

    // >>> [S1-T25] bắt đầu: test AC-US10 thêm nhân khẩu (kiểm tra logic của T24)
    private TestApp app;
    private Household household;

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
        household = app.household("A-101");
    }

    private ValidationException invalid(ResidentForm form) {
        return assertThrows(ValidationException.class, () -> app.ctx.residents.add(household.id(), form));
    }

    @Test
    @DisplayName("AC-US10-01: thêm nhân khẩu hợp lệ, số CCCD để trống vẫn lưu được")
    void ac_us10_01_valid_resident_saved_without_id_number() {
        Resident saved = app.ctx.residents.add(household.id(),
                new ResidentForm("  Nguyễn Văn A ", "15/05/1990", Gender.MALE, "Chủ hộ", "  "));
        assertTrue(saved.id() > 0);
        assertEquals("Nguyễn Văn A", saved.fullName());
        assertNull(saved.idNumber());
        assertEquals(1, app.ctx.residents.listByHousehold(household.id()).size());
    }

    @Test
    @DisplayName("AC-US10-01: số CCCD 12 chữ số và CMND 9 chữ số được chấp nhận")
    void ac_us10_01_id_number_formats() {
        app.ctx.residents.add(household.id(), new ResidentForm("A", "01/01/1990", Gender.FEMALE, "Vợ", "001090000001"));
        app.ctx.residents.add(household.id(), new ResidentForm("B", "01/01/1990", Gender.FEMALE, "Vợ", "123456789"));
        assertEquals(2, app.countRows("residents"));
    }

    @Test
    @DisplayName("AC-US10-02: thiếu họ tên, ngày sinh, giới tính hoặc quan hệ thì không lưu và báo đúng trường")
    void ac_us10_02_required_fields_enforced() {
        assertTrue(invalid(new ResidentForm("", "15/05/1990", Gender.MALE, "Chủ hộ", null)).fieldErrors().containsKey("fullName"));
        assertTrue(invalid(new ResidentForm("A", "", Gender.MALE, "Chủ hộ", null)).fieldErrors().containsKey("dateOfBirth"));
        assertTrue(invalid(new ResidentForm("A", "15/05/1990", null, "Chủ hộ", null)).fieldErrors().containsKey("gender"));
        assertTrue(invalid(new ResidentForm("A", "15/05/1990", Gender.MALE, " ", null)).fieldErrors().containsKey("relationToOwner"));
        assertEquals(0, app.countRows("residents"));
    }

    @Test
    @DisplayName("AC-US10: ngày sinh sai định dạng, không tồn tại hoặc ở tương lai bị từ chối; CCCD sai bị từ chối")
    void ac_us10_invalid_dates_and_id_rejected() {
        for (String badDate : List.of("1990-05-15", "31/02/2000", "15/13/2000", "abc", "15/05/3000", "01/01/1800")) {
            assertTrue(invalid(new ResidentForm("A", badDate, Gender.MALE, "Chủ hộ", null)).fieldErrors().containsKey("dateOfBirth"),
                    "Ngày sinh '" + badDate + "' phải bị từ chối");
        }
        assertTrue(invalid(new ResidentForm("A", "15/05/1990", Gender.MALE, "Chủ hộ", "12345")).fieldErrors().containsKey("idNumber"));
        assertTrue(invalid(new ResidentForm("A", "15/05/1990", Gender.MALE, "Chủ hộ", "12345678a")).fieldErrors().containsKey("idNumber"));
        assertEquals(0, app.countRows("residents"));
    }

    @Test
    @DisplayName("T24: thêm vào hộ không tồn tại báo NotFound")
    void adding_to_missing_household_is_not_found() {
        assertThrows(NotFoundException.class, () -> app.ctx.residents.add(9999, TestApp.residentForm("A")));
    }
    // <<< [S1-T25] kết thúc
}
