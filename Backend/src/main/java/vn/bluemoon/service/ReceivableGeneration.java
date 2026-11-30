package vn.bluemoon.service;

import java.util.List;
import java.util.stream.Collectors;

import vn.bluemoon.model.Fee;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.Receivable;
import vn.bluemoon.model.RoundingRule;

// >>> [S2-T12][S2-T13] bắt đầu: kết quả một lần sinh khoản phải thu (đã tạo / đã tồn tại / bị bỏ qua) và thông báo cho người dùng
/**
 * [S2-T13] Kết quả một lần sinh khoản phải thu cho một khoản thu: các khoản vừa tạo, các hộ đã có sẵn từ trước ([S2-T12], không tạo
 * trùng) và các hộ bị bỏ qua kèm lý do (diện tích không hợp lệ, AC-US19-03).
 */
public record ReceivableGeneration(Fee fee, RoundingRule rounding, List<Receivable> created, List<Household> alreadyExisting,
                                   List<Skipped> skipped) {

    /** Một hộ bị bỏ qua và lý do để người dùng sửa lại. */
    public record Skipped(Household household, String reason) {
    }

    public ReceivableGeneration {
        created = List.copyOf(created);
        alreadyExisting = List.copyOf(alreadyExisting);
        skipped = List.copyOf(skipped);
    }

    /** Có hộ nào bị bỏ qua (cần sửa lại dữ liệu) không. */
    public boolean hasWarnings() {
        return !skipped.isEmpty();
    }

    /** Thông báo tiếng Việt cho người dùng: số khoản tạo mới, số hộ đã tồn tại, danh sách hộ bị bỏ qua. */
    public String message() {
        StringBuilder sb = new StringBuilder();
        String target = "\"" + fee.name() + "\" kỳ " + fee.period();
        if (!created.isEmpty()) {
            sb.append("Đã sinh ").append(created.size()).append(" khoản phải thu cho ").append(target).append('.');
        } else if (!alreadyExisting.isEmpty()) {
            sb.append("Các khoản phải thu của ").append(target).append(" đã tồn tại (")
                    .append(alreadyExisting.size()).append(" hộ), không tạo bản ghi nào mới.");
        } else {
            sb.append("Không sinh được khoản phải thu nào cho ").append(target).append('.');
        }
        if (!created.isEmpty() && !alreadyExisting.isEmpty()) {
            sb.append("\n").append(alreadyExisting.size()).append(" hộ đã có khoản phải thu từ trước nên được giữ nguyên.");
        }
        if (!skipped.isEmpty()) {
            sb.append("\nCẢNH BÁO: bỏ qua ").append(skipped.size())
                    .append(" hộ có diện tích không hợp lệ hoặc không tính được số tiền, hãy sửa lại rồi sinh lại:");
            sb.append(skipped.stream()
                    .map(s -> "\n - " + s.household().apartmentNumber() + " (" + s.household().ownerName() + "): " + s.reason())
                    .collect(Collectors.joining()));
        }
        return sb.toString();
    }
}
// <<< [S2-T12][S2-T13] kết thúc
