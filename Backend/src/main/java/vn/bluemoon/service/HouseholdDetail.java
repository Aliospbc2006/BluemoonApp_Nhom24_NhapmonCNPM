package vn.bluemoon.service;

import java.util.List;

import vn.bluemoon.model.Household;

/** [S1-T27][S1-T28] Chi tiết hộ gia đình: thông tin hộ + danh sách nhân khẩu (có thể rỗng, không phải lỗi). */
// >>> [S1-T27][S1-T28] bắt đầu: chi tiết hộ: thông tin hộ và danh sách nhân khẩu
public record HouseholdDetail(Household household, List<ResidentView> residents) {
// <<< [S1-T27][S1-T28] kết thúc
}
