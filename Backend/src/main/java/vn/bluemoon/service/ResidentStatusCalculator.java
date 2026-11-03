package vn.bluemoon.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import vn.bluemoon.model.Movement;
import vn.bluemoon.model.MovementType;
import vn.bluemoon.model.ResidentStatus;

/**
 * [S1-T37] Quy tắc trạng thái theo ngày hiệu lực (thuần tính toán, không truy cập DB):
 * - Chuyển đến / sinh: cư trú từ ngày hiệu lực. Chuyển đi / mất: rời đi từ ngày hiệu lực (không xóa).
 * - Trước biến động đầu tiên: "Chưa chuyển đến" nếu biến động đầu là chuyển đến/sinh, ngược lại "Đang cư trú".
 * - Không có biến động nào: "Đang cư trú" (nhân khẩu thêm trực tiếp ở US-10).
 * [S1-T39] Biến động ghi cho ngày tương lai chưa làm đổi trạng thái hôm nay (T40).
 */
public final class ResidentStatusCalculator {

    // >>> [S1-T37] bắt đầu: tính trạng thái cư trú tại một ngày từ chuỗi biến động
    private static final Comparator<Movement> ORDER =
            Comparator.comparing(Movement::effectiveDate).thenComparingLong(Movement::id);

    private ResidentStatusCalculator() {
    }

    public static ResidentStatus statusOn(List<Movement> movements, LocalDate date) {
        List<Movement> sorted = movements.stream().sorted(ORDER).toList();
        if (sorted.isEmpty()) {
            return ResidentStatus.RESIDING;
        }
        Movement last = null;
        for (Movement m : sorted) {
            if (m.effectiveDate().isAfter(date)) {
                break;
            }
            last = m;
        }
        if (last != null) {
            return last.type().joins() ? ResidentStatus.RESIDING : ResidentStatus.LEFT;
        }
        return sorted.get(0).type().joins() ? ResidentStatus.NOT_YET : ResidentStatus.RESIDING;
    }
    // <<< [S1-T37] kết thúc

}
