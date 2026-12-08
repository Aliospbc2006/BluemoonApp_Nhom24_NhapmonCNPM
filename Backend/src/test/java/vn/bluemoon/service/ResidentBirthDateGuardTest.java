package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Gender;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.MovementType;
import vn.bluemoon.model.PeriodType;
import vn.bluemoon.model.Resident;
import vn.bluemoon.model.Role;

/**
 * [S3-T39] Test sửa L-01 ({@code ResidentService.update}): ngày sinh mới không được SAU ngày hiệu lực của biến động đã ghi hoặc SAU ngày bắt đầu tạm trú / tạm vắng đã ghi
 * (các ngày đó vốn bị chặn trước ngày sinh khi ghi). Lỗi gắn vào trường {@code dateOfBirth}, nêu ngày đang cản, dữ liệu cũ giữ nguyên. Bổ sung cho
 * {@code RegressionSprint1Test.l01_birth_date_edit_must_not_pass_existing_movements_and_periods} (ca cơ bản).
 */
class ResidentBirthDateGuardTest {

    // >>> [S3-T39] bắt đầu: test L-01: biên ngày sinh với biến động và tạm trú / tạm vắng, nhiều bản ghi, thông báo nêu ngày, dữ liệu cũ giữ nguyên
    private static ResidentForm form(String name, String birth) {
        return new ResidentForm(name, birth, Gender.MALE, "Chủ hộ", null);
    }

    private static TestApp adminApp() {
        TestApp app = TestApp.create();
        app.loginAdmin();
        return app;
    }

    @Test
    @DisplayName("Biên với biến động: ngày sinh trước hoặc đúng ngày hiệu lực thì sửa được; sau ngày hiệu lực (kể cả chỉ một ngày) bị từ chối, nêu ngày và loại biến động")
    void birth_date_boundary_against_movement() {
        TestApp app = adminApp();
        Household h = app.household("A-101");
        Resident moved = app.ctx.movements.recordArrival(h.id(), TestApp.residentForm("Nguyễn Văn Mẫu"), new MovementForm(MovementType.ARRIVE, "01/10/2026", null));

        ValidationException late = assertThrows(ValidationException.class, () -> app.ctx.residents.update(moved.id(), form("Nguyễn Văn Mẫu", "02/10/2026")));
        assertTrue(late.fieldErrors().get("dateOfBirth").contains("01/10/2026") && late.fieldErrors().get("dateOfBirth").contains("Chuyển đến"), late.getMessage());
        assertEquals(LocalDate.of(1990, 5, 15), app.ctx.residents.get(moved.id()).dateOfBirth(), "Dữ liệu cũ giữ nguyên");

        assertEquals(LocalDate.of(2026, 10, 1), app.ctx.residents.update(moved.id(), form("Nguyễn Văn Mẫu", "01/10/2026")).dateOfBirth(), "Đúng ngày hiệu lực: sinh trong ngày chuyển đến vẫn hợp lý");
        assertEquals(LocalDate.of(2026, 9, 30), app.ctx.residents.update(moved.id(), form("Nguyễn Văn Mẫu", "30/09/2026")).dateOfBirth());
        assertEquals(LocalDate.of(1980, 1, 1), app.ctx.residents.update(moved.id(), form("Nguyễn Văn Mẫu", "01/01/1980")).dateOfBirth());
    }

    @Test
    @DisplayName("Biên với tạm trú / tạm vắng: sau ngày bắt đầu bị từ chối (chỉ xét ngày bắt đầu, không xét ngày kết thúc); nhiều bản ghi thì chặn ở ngày cản sớm nhất bị vượt")
    void birth_date_boundary_against_temporary_periods() {
        TestApp app = adminApp();
        Household h = app.household("A-101");
        Resident person = app.resident(h.id(), "Lê Thị Mẫu");
        app.ctx.periods.record(person.id(), new TemporaryPeriodForm(PeriodType.TEMP_ABSENCE, "20/10/2026", "25/10/2026", "Đi xa"));
        app.ctx.periods.record(person.id(), new TemporaryPeriodForm(PeriodType.TEMP_RESIDENCE, "05/10/2026", "06/10/2026", "Ở nhờ"));

        ValidationException late = assertThrows(ValidationException.class, () -> app.ctx.residents.update(person.id(), form("Lê Thị Mẫu", "06/10/2026")));
        assertTrue(late.fieldErrors().get("dateOfBirth").contains("05/10/2026") && late.fieldErrors().get("dateOfBirth").contains("tạm trú"), late.getMessage());
        assertEquals(LocalDate.of(1990, 5, 15), app.ctx.residents.get(person.id()).dateOfBirth());
        assertEquals(LocalDate.of(2026, 10, 5), app.ctx.residents.update(person.id(), form("Lê Thị Mẫu", "05/10/2026")).dateOfBirth());
    }

    @Test
    @DisplayName("Không đổi ngày sinh thì sửa các trường khác vẫn được dù đã có biến động; lỗi ngày sinh gộp với lỗi khác của form; sai định dạng ngày vẫn báo lỗi định dạng")
    void other_edits_are_unaffected_and_errors_are_merged() {
        TestApp app = adminApp();
        Household h = app.household("A-101");
        Resident moved = app.ctx.movements.recordArrival(h.id(), TestApp.residentForm("Nguyễn Văn Mẫu"), new MovementForm(MovementType.ARRIVE, "01/10/2026", null));

        Resident renamed = app.ctx.residents.update(moved.id(), form("Nguyễn Văn Đổi Tên", "15/05/1990"));
        assertEquals("Nguyễn Văn Đổi Tên", renamed.fullName());

        ValidationException both = assertThrows(ValidationException.class, () -> app.ctx.residents.update(moved.id(),
                new ResidentForm("", "15/10/2026", null, "Chủ hộ", null)));
        assertTrue(both.fieldErrors().containsKey("fullName") && both.fieldErrors().containsKey("dateOfBirth") && both.fieldErrors().containsKey("gender"), both.getMessage());

        ValidationException format = assertThrows(ValidationException.class, () -> app.ctx.residents.update(moved.id(), form("Nguyễn Văn Mẫu", "31/02/2026")));
        assertTrue(format.fieldErrors().containsKey("dateOfBirth") && !format.fieldErrors().get("dateOfBirth").contains("hiệu lực"), format.getMessage());
        assertEquals("Nguyễn Văn Đổi Tên", app.ctx.residents.get(moved.id()).fullName(), "Mọi lần lỗi đều giữ nguyên bản gốc");
    }

    @Test
    @DisplayName("Người không có biến động hay tạm trú sửa ngày sinh tự do; Thủ quỹ vẫn bị chặn quyền sửa như trước")
    void unaffected_resident_and_permission() {
        TestApp app = TestApp.create();
        app.addAccount("thu.quy", Role.TREASURER, "MatKhau#Thuquy1");
        app.loginAdmin();
        Household h = app.household("A-101");
        Resident free = app.resident(h.id(), "Trần Thị Tự Do");
        assertEquals(LocalDate.of(2000, 1, 1), app.ctx.residents.update(free.id(), form("Trần Thị Tự Do", "01/01/2000")).dateOfBirth());
        app.ctx.auth.logout();
        app.ctx.auth.login("thu.quy", "MatKhau#Thuquy1");
        assertThrows(AccessDeniedException.class, () -> app.ctx.residents.update(free.id(), form("Trần Thị Tự Do", "02/02/2002")));
    }
    // <<< [S3-T39] kết thúc
}
