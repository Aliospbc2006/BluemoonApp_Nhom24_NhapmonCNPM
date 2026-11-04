package vn.bluemoon.service;

import vn.bluemoon.model.MovementType;

/** [S1-T38] Dữ liệu form biến động nhân khẩu. */
public record MovementForm(MovementType type, String effectiveDateText, String note) {
}
