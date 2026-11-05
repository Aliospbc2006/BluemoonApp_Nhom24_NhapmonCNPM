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

    // >>> [S1-T39] bắt đầu: phát lại chuỗi biến động để phát hiện bước không hợp lệ
    /**
     * [S1-T39] Phát lại toàn bộ chuỗi biến động theo thứ tự thời gian và trả về lý do nếu có bước không hợp lệ:
     * chuyển đến/sinh khi đang cư trú, chuyển đi/mất khi không cư trú, hoặc có biến động sau khi đã mất.
     */
    public static Optional<String> findViolation(List<Movement> movements) {
        List<Movement> sorted = movements.stream().sorted(ORDER).toList();
        if (sorted.isEmpty()) {
            return Optional.empty();
        }
        ResidentStatus state = sorted.get(0).type().joins() ? ResidentStatus.NOT_YET : ResidentStatus.RESIDING;
        boolean deceased = false;
        for (Movement m : sorted) {
            String date = InputParsers.format(m.effectiveDate());
            if (deceased) {
                return Optional.of("Nhân khẩu đã được ghi nhận mất nên không thể thêm biến động sau đó.");
            }
            if (m.type().joins()) {
                if (state == ResidentStatus.RESIDING) {
                    return Optional.of("Nhân khẩu đang cư trú tại ngày " + date + " nên không thể ghi \""
                            + m.type() + "\".");
                }
                state = ResidentStatus.RESIDING;
            } else {
                if (state != ResidentStatus.RESIDING) {
                    return Optional.of("Nhân khẩu không đang cư trú tại ngày " + date + " nên không thể ghi \""
                            + m.type() + "\".");
                }
                state = ResidentStatus.LEFT;
                deceased = m.type() == MovementType.DEATH;
            }
        }
        return Optional.empty();
    }
    // <<< [S1-T39] kết thúc
}
