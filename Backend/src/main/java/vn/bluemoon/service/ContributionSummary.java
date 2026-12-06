package vn.bluemoon.service;

import java.math.BigDecimal;

import vn.bluemoon.model.Fee;

/**
 * [S3-T16] Tóm tắt một đợt đóng góp tự nguyện trong danh sách chọn đợt (US-33): đợt (khoản thu tự nguyện đã gắn với một kỳ), tổng số tiền đã đóng góp, số hộ
 * đã đóng góp và số lần đóng góp còn hiệu lực. Đợt chưa có đóng góp có mọi số bằng 0. Chỉ {@link ContributionStatisticsService} tạo.
 */
public record ContributionSummary(Fee fee, BigDecimal total, int contributorCount, int paymentCount) {

    // >>> [S3-T16] bắt đầu: đợt chưa có ai đóng góp
    public boolean isEmpty() {
        return contributorCount == 0;
    }
    // <<< [S3-T16] kết thúc
}
