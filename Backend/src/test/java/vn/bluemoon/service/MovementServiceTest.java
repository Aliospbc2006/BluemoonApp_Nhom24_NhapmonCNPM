package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.MovementType;
import vn.bluemoon.model.Resident;
import vn.bluemoon.model.ResidentStatus;

/** [S1-T40] Test US-12 biến động nhân khẩu, gồm cả ngày hiệu lực ở tương lai. Logic ở [S1-T37][S1-T39]. Hôm nay (đồng hồ giả) = 03/11/2026. */
class MovementServiceTest {

    // >>> [S1-T39][S1-T40] bắt đầu: dựng ứng dụng thử, hàm phụ
    private TestApp app;
    private Household household;

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
        household = app.household("A-101");
    }

    private ResidentStatus statusOf(long residentId) {
        return app.ctx.residents.listByHousehold(household.id()).stream()
                .filter(v -> v.resident().id() == residentId).findFirst().orElseThrow().status();
    }

    private ValidationException invalid(long residentId, MovementType type, String date) {
        return assertThrows(ValidationException.class,
                () -> app.ctx.movements.record(residentId, new MovementForm(type, date, null)));
    }

    // ---------- Chuyển đến / sinh ----------
    // <<< [S1-T39][S1-T40] kết thúc

    // >>> [S1-T39] bắt đầu: test chuyển đến / sinh thêm nhân khẩu mới
    @Test
    @DisplayName("AC-US12-01: chuyển đến thêm nhân khẩu mới, đang cư trú từ ngày hiệu lực")
    void ac_us12_01_arrival_adds_resident_residing_from_effective_date() {
        Resident arrived = app.ctx.movements.recordArrival(household.id(), TestApp.residentForm("Người Mới Đến"),
                new MovementForm(MovementType.ARRIVE, "01/11/2026", "Chuyển từ quê lên"));
        assertEquals(ResidentStatus.RESIDING, statusOf(arrived.id()));
        assertEquals(1, app.ctx.movements.history(arrived.id()).size());
    }

    @Test
    @DisplayName("AC-US12-01: sinh con thêm nhân khẩu mới")
    void ac_us12_01_birth_adds_resident() {
        Resident baby = app.ctx.movements.recordArrival(household.id(),
                new ResidentForm("Em Bé", "02/11/2026", vn.bluemoon.model.Gender.FEMALE, "Con", null),
                new MovementForm(MovementType.BIRTH, "02/11/2026", null));
        assertEquals(ResidentStatus.RESIDING, statusOf(baby.id()));
    }
    // <<< [S1-T39] kết thúc

    // >>> [S1-T40] bắt đầu: test chuyển đến ngày hiệu lực trong tương lai
    @Test
    @DisplayName("T40: chuyển đến có ngày hiệu lực trong tương lai thì hôm nay chưa chuyển đến, đến ngày thì cư trú")
    void t40_future_arrival_not_residing_until_effective_date() {
        Resident arrived = app.ctx.movements.recordArrival(household.id(), TestApp.residentForm("Sắp Đến"),
                new MovementForm(MovementType.ARRIVE, "10/11/2026", null));
        assertEquals(ResidentStatus.NOT_YET, statusOf(arrived.id()));
        app.clock.advanceDays(7);
        assertEquals(ResidentStatus.RESIDING, statusOf(arrived.id()));
    }

    // ---------- Chuyển đi / mất ----------
    // <<< [S1-T40] kết thúc

    // >>> [S1-T39] bắt đầu: test chuyển đi giữ nguyên nhân khẩu
    @Test
    @DisplayName("AC-US12-02: chuyển đi đánh dấu đã rời đi từ ngày hiệu lực, KHÔNG xóa, vẫn trong danh sách và lịch sử")
    void ac_us12_02_departure_marks_left_but_keeps_resident() {
        Resident resident = app.resident(household.id(), "Người Chuyển Đi");
        app.ctx.movements.record(resident.id(), new MovementForm(MovementType.DEPART, "01/11/2026", "Chuyển đi nơi khác"));
        assertEquals(ResidentStatus.LEFT, statusOf(resident.id()));
        assertEquals(1, app.ctx.residents.listByHousehold(household.id()).size());
        assertEquals(1, app.countRows("residents"));
        assertEquals(1, app.ctx.movements.history(resident.id()).size());
    }
    // <<< [S1-T39] kết thúc

    // >>> [S1-T40] bắt đầu: test chuyển đi ngày hiệu lực trong tương lai
    @Test
    @DisplayName("T40: chuyển đi ghi cho tháng sau thì hôm nay vẫn đang cư trú, qua ngày hiệu lực mới rời đi")
    void t40_future_departure_does_not_change_today() {
        Resident resident = app.resident(household.id(), "Sắp Chuyển Đi");
        app.ctx.movements.record(resident.id(), new MovementForm(MovementType.DEPART, "03/12/2026", null));
        assertEquals(ResidentStatus.RESIDING, statusOf(resident.id()));
        app.clock.advanceDays(29);
        assertEquals(ResidentStatus.RESIDING, statusOf(resident.id()));
        app.clock.advanceDays(1);
        assertEquals(ResidentStatus.LEFT, statusOf(resident.id()));
    }
    // <<< [S1-T40] kết thúc

    // >>> [S1-T39] bắt đầu: test mất, chuyển đến lại, kiểm tra dữ liệu, thứ tự chuỗi biến động
    @Test
    @DisplayName("AC-US12-02: ghi mất đánh dấu rời đi và không cho thêm biến động sau đó")
    void ac_us12_02_death_is_final() {
        Resident resident = app.resident(household.id(), "Người Đã Mất");
        app.ctx.movements.record(resident.id(), new MovementForm(MovementType.DEATH, "01/11/2026", null));
        assertEquals(ResidentStatus.LEFT, statusOf(resident.id()));
        assertTrue(invalid(resident.id(), MovementType.ARRIVE, "02/11/2026").fieldErrors().containsKey("type"));
    }

    @Test
    @DisplayName("AC-US12: nhân khẩu đã chuyển đi có thể chuyển đến lại")
    void returning_after_departure_is_allowed() {
        Resident resident = app.resident(household.id(), "Người Quay Lại");
        app.ctx.movements.record(resident.id(), new MovementForm(MovementType.DEPART, "01/10/2026", null));
        app.ctx.movements.record(resident.id(), new MovementForm(MovementType.ARRIVE, "01/11/2026", null));
        assertEquals(ResidentStatus.RESIDING, statusOf(resident.id()));
    }

    // ---------- Kiểm tra dữ liệu ----------

    @Test
    @DisplayName("AC-US12-03: thiếu hoặc sai ngày hiệu lực bị từ chối")
    void ac_us12_03_effective_date_required() {
        Resident resident = app.resident(household.id(), "Người A");
        assertTrue(invalid(resident.id(), MovementType.DEPART, "").fieldErrors().containsKey("effectiveDate"));
        assertTrue(invalid(resident.id(), MovementType.DEPART, "31/02/2026").fieldErrors().containsKey("effectiveDate"));
        assertTrue(invalid(resident.id(), MovementType.DEPART, "hôm qua").fieldErrors().containsKey("effectiveDate"));
        assertEquals(0, app.countRows("movements"));
    }

    @Test
    @DisplayName("AC-US12-03: thiếu loại biến động bị từ chối")
    void ac_us12_03_type_required() {
        Resident resident = app.resident(household.id(), "Người A");
        assertTrue(invalid(resident.id(), null, "01/11/2026").fieldErrors().containsKey("type"));
    }

    @Test
    @DisplayName("T39: không chuyển đi hai lần, không chuyển đến khi đang cư trú")
    void sequence_rules_are_enforced() {
        Resident resident = app.resident(household.id(), "Người A");
        assertTrue(invalid(resident.id(), MovementType.ARRIVE, "01/11/2026").fieldErrors().containsKey("type"));
        app.ctx.movements.record(resident.id(), new MovementForm(MovementType.DEPART, "01/11/2026", null));
        assertTrue(invalid(resident.id(), MovementType.DEPART, "02/11/2026").fieldErrors().containsKey("type"));
        assertEquals(1, app.countRows("movements"));
    }

    @Test
    @DisplayName("T39: ghi biến động chen vào quá khứ làm chuỗi sai thì bị từ chối")
    void backdated_movement_that_breaks_sequence_is_rejected() {
        Resident resident = app.resident(household.id(), "Người A");
        app.ctx.movements.record(resident.id(), new MovementForm(MovementType.DEPART, "01/11/2026", null));
        app.ctx.movements.record(resident.id(), new MovementForm(MovementType.ARRIVE, "02/11/2026", null));
        // chuyển đi thêm vào ngày 30/10 làm ngày 01/11 thành chuyển đi lần thứ hai
        assertTrue(invalid(resident.id(), MovementType.DEPART, "30/10/2026").fieldErrors().containsKey("type"));
    }

    @Test
    @DisplayName("T39: ngày hiệu lực không được trước ngày sinh")
    void effective_date_cannot_precede_birth() {
        Resident resident = app.resident(household.id(), "Người A"); // sinh 15/05/1990
        assertTrue(invalid(resident.id(), MovementType.DEPART, "01/01/1985").fieldErrors().containsKey("effectiveDate"));
    }

    @Test
    @DisplayName("T39: thêm người mới chỉ chấp nhận chuyển đến/sinh; lỗi thì không tạo nhân khẩu (giao dịch)")
    void new_person_requires_joining_type_and_is_atomic() {
        assertThrows(ValidationException.class, () -> app.ctx.movements.recordArrival(household.id(),
                TestApp.residentForm("Người B"), new MovementForm(MovementType.DEPART, "01/11/2026", null)));
        assertThrows(ValidationException.class, () -> app.ctx.movements.recordArrival(household.id(),
                TestApp.residentForm("Người C"), new MovementForm(MovementType.ARRIVE, "", null)));
        assertThrows(ValidationException.class, () -> app.ctx.movements.recordArrival(household.id(),
                TestApp.residentForm(""), new MovementForm(MovementType.ARRIVE, "01/11/2026", null)));
        assertEquals(0, app.countRows("residents"));
        assertEquals(0, app.countRows("movements"));
    }
    // <<< [S1-T39] kết thúc

    // >>> [S1-T37] bắt đầu: test tính trạng thái thuần túy theo ngày
    @Test
    @DisplayName("T37: tính trạng thái thuần túy theo ngày (cùng ngày, trước biến động đầu)")
    void status_calculation_edge_cases() {
        var depart = new vn.bluemoon.model.Movement(1, 1, MovementType.DEPART, java.time.LocalDate.of(2026, 11, 3), null, "t");
        var arrive = new vn.bluemoon.model.Movement(2, 1, MovementType.ARRIVE, java.time.LocalDate.of(2026, 11, 3), null, "t");
        var day = java.time.LocalDate.of(2026, 11, 3);
        assertEquals(ResidentStatus.RESIDING, ResidentStatusCalculator.statusOn(java.util.List.of(), day));
        assertEquals(ResidentStatus.RESIDING, ResidentStatusCalculator.statusOn(java.util.List.of(depart), day.minusDays(1)));
        assertEquals(ResidentStatus.LEFT, ResidentStatusCalculator.statusOn(java.util.List.of(depart), day));
        assertEquals(ResidentStatus.NOT_YET, ResidentStatusCalculator.statusOn(java.util.List.of(arrive), day.minusDays(1)));
        assertEquals(ResidentStatus.RESIDING, ResidentStatusCalculator.statusOn(java.util.List.of(depart, arrive), day));
    }

    // ---------- Ghi lùi trước biến động đầu tiên (kết quả rà soát) ----------
    // <<< [S1-T37] kết thúc

    // >>> [S1-T39] bắt đầu: test ghi lùi trước biến động đầu tiên, loại Sinh / Mất (kết quả rà soát)
    @Test
    @DisplayName("T39: không ghi chuyển đi lùi về trước ngày chuyển đến đầu tiên (không làm đảo trạng thái ban đầu)")
    void departure_before_first_arrival_is_rejected() {
        Resident arrived = app.ctx.movements.recordArrival(household.id(), TestApp.residentForm("Sắp Đến"),
                new MovementForm(MovementType.ARRIVE, "10/11/2026", null));
        assertTrue(invalid(arrived.id(), MovementType.DEPART, "05/11/2026").fieldErrors().containsKey("effectiveDate"));
        assertEquals(ResidentStatus.NOT_YET, statusOf(arrived.id()));
        assertEquals(1, app.ctx.movements.history(arrived.id()).size());
    }

    @Test
    @DisplayName("T39: không ghi chuyển đến lùi về trước biến động đầu tiên của người đã cư trú sẵn")
    void arrival_before_first_departure_is_rejected() {
        Resident resident = app.resident(household.id(), "Người Ở Sẵn");
        app.ctx.movements.record(resident.id(), new MovementForm(MovementType.DEPART, "01/10/2026", null));
        assertTrue(invalid(resident.id(), MovementType.ARRIVE, "01/09/2026").fieldErrors().containsKey("effectiveDate"));
        assertEquals(1, app.ctx.movements.history(resident.id()).size());
    }

    @Test
    @DisplayName("T39: loại Sinh chỉ dùng khi thêm người mới; loại Mất không ghi cho ngày tương lai")
    void birth_only_for_new_person_and_death_not_in_future() {
        Resident resident = app.resident(household.id(), "Người A");
        app.ctx.movements.record(resident.id(), new MovementForm(MovementType.DEPART, "01/10/2026", null));
        assertTrue(invalid(resident.id(), MovementType.BIRTH, "01/11/2026").fieldErrors().containsKey("type"));
        Resident other = app.resident(household.id(), "Người B");
        assertTrue(invalid(other.id(), MovementType.DEATH, "04/11/2026").fieldErrors().containsKey("effectiveDate"));
        app.ctx.movements.record(other.id(), new MovementForm(MovementType.DEATH, "03/11/2026", null));
        assertEquals(ResidentStatus.LEFT, statusOf(other.id()));
    }
    // <<< [S1-T39] kết thúc
}
