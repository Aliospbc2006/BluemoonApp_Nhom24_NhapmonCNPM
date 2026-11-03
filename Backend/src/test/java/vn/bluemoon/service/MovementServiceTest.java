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

}
