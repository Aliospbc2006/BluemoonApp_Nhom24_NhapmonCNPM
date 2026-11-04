package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Method;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.dao.AccountDao;
import vn.bluemoon.dao.HouseholdDao;
import vn.bluemoon.dao.MovementDao;
import vn.bluemoon.dao.ResidentDao;
import vn.bluemoon.dao.TemporaryPeriodDao;
import vn.bluemoon.model.Gender;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.Resident;

/** [S1-T35] Test AC-US11 sửa nhân khẩu (logic ở [S1-T34]). */
class ResidentEditTest {

    // >>> [S1-T35] bắt đầu: test AC-US11 sửa nhân khẩu (kiểm tra logic của T34)
    private TestApp app;
    private Household household;

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
        household = app.household("A-101");
    }

    @Test
    @DisplayName("AC-US11-01: sửa hợp lệ thì lưu thay đổi và vẫn thuộc hộ cũ")
    void ac_us11_01_valid_edit_saved() {
        Resident resident = app.resident(household.id(), "Tên Cũ");
        app.ctx.residents.update(resident.id(),
                new ResidentForm("Tên Mới", "20/06/1991", Gender.FEMALE, "Vợ", "001091000001"));
        Resident reloaded = app.ctx.residents.get(resident.id());
        assertEquals("Tên Mới", reloaded.fullName());
        assertEquals(Gender.FEMALE, reloaded.gender());
        assertEquals(household.id(), reloaded.householdId());
    }

    @Test
    @DisplayName("AC-US11-02: sửa không hợp lệ thì giữ nguyên dữ liệu gốc")
    void ac_us11_02_invalid_edit_keeps_original() {
        Resident resident = app.resident(household.id(), "Tên Cũ");
        assertThrows(ValidationException.class, () -> app.ctx.residents.update(resident.id(),
                new ResidentForm("", "20/06/1991", Gender.FEMALE, "Vợ", null)));
        assertEquals(resident, app.ctx.residents.get(resident.id()));
    }

    @Test
    @DisplayName("AC-US11-03: không có chức năng xóa nhân khẩu ở bất kỳ tầng nào (service, DAO)")
    void ac_us11_03_there_is_no_delete_anywhere() {
        List<Class<?>> classes = List.of(ResidentService.class, ResidentDao.class, HouseholdService.class,
                HouseholdDao.class, MovementService.class, MovementDao.class, TemporaryPeriodService.class,
                TemporaryPeriodDao.class, AccountDao.class, AccountService.class);
        for (Class<?> type : classes) {
            for (Method method : type.getDeclaredMethods()) {
                String name = method.getName().toLowerCase();
                assertFalse(name.startsWith("delete") || name.startsWith("remove") || name.startsWith("purge"),
                        type.getSimpleName() + "." + method.getName() + " là phương thức xóa");
            }
        }
    }

    @Test
    @DisplayName("T34: sửa nhân khẩu không tồn tại báo NotFound")
    void editing_missing_resident_is_not_found() {
        assertThrows(NotFoundException.class, () -> app.ctx.residents.update(9999, TestApp.residentForm("A")));
    }
    // <<< [S1-T35] kết thúc
}
