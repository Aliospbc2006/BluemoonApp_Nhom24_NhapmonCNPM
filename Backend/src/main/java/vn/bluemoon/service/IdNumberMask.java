package vn.bluemoon.service;

import vn.bluemoon.model.Resident;

/**
 * US-35: MỘT hàm che số giấy tờ tùy thân dùng chung cho mọi nơi số này được hiển thị trong danh sách và kết quả tìm kiếm.
 * [S3-T26] {@link #mask}: chỉ giữ 4 ký tự cuối, phần còn lại thay bằng dấu sao, mỗi ký tự bị che một dấu sao (số 9 chữ số hiện {@code *****6789}); ĐỀ XUẤT, chờ PO (docs/Luu_Y_Cho_PO_S3.md).
 * {@link #maskedCopy}: bản sao nhân khẩu với số đã che, dùng khi dựng danh sách ({@code ResidentViewBuilder}).
 */
public final class IdNumberMask {

    // >>> [S3-T26] bắt đầu: hàm che số giấy tờ dùng chung (4 ký tự cuối, số ngắn che hết) và bản sao nhân khẩu đã che
    /** Số ký tự cuối được hiển thị (mục tiêu đề xuất của AC-US35-01, chưa chốt). */
    public static final int VISIBLE_TAIL = 4;

    /** Ký tự thay cho mỗi ký tự bị che. */
    public static final char MASK_CHAR = '*';

    private IdNumberMask() {
    }

    /**
     * Che số giấy tờ: giữ {@link #VISIBLE_TAIL} ký tự cuối, các ký tự còn lại thành {@link #MASK_CHAR}. Số có không quá 4 ký tự thì che hết (hiện cả 4 ký tự
     * của số 4 ký tự là lộ nguyên số). null hoặc chuỗi rỗng (hoặc chỉ khoảng trắng) cho chuỗi rỗng, nghĩa là nhân khẩu chưa có số. Che rồi che lại cho cùng kết quả.
     */
    public static String mask(String idNumber) {
        String text = idNumber == null ? "" : idNumber.strip();
        int length = text.length();
        if (length == 0) {
            return "";
        }
        int visible = length > VISIBLE_TAIL ? VISIBLE_TAIL : 0;
        return String.valueOf(MASK_CHAR).repeat(length - visible) + text.substring(length - visible);
    }

    /** Bản sao của nhân khẩu với số giấy tờ đã che; nhân khẩu chưa có số (null) vẫn là null. Các trường khác giữ nguyên. */
    public static Resident maskedCopy(Resident resident) {
        if (resident.idNumber() == null) {
            return resident;
        }
        return new Resident(resident.id(), resident.householdId(), resident.fullName(), resident.dateOfBirth(), resident.gender(),
                resident.relationToOwner(), mask(resident.idNumber()));
    }
    // <<< [S3-T26] kết thúc
}
