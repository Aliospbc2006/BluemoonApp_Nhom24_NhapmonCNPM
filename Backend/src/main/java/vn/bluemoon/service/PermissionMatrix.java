package vn.bluemoon.service;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import vn.bluemoon.model.Role;

/**
 * [S1-T45] Ma trận vai trò - chức năng, MỘT chỗ duy nhất. ĐỀ XUẤT, chờ PO xác nhận (OQ-04): khi PO đổi,
 * chỉ sửa tại đây. Thủ quỹ theo AC-US05: không thêm/sửa hộ, nhân khẩu, khoản thu, đơn giá, tài khoản; được tìm hộ,
 * tra khoản thu, ghi nhận/in phiếu thu. Việc Thủ quỹ xem danh sách nhân khẩu trong chi tiết hộ là giả định cần PO xác nhận.
 * [S1-T47] Dùng bởi SessionContext để kiểm tra quyền.
 */
public final class PermissionMatrix {

    // >>> [S1-T45] bắt đầu: bảng ma trận vai trò - chức năng, MỘT chỗ duy nhất (đề xuất chờ PO)
    private static final Map<Role, Set<Permission>> MATRIX = new EnumMap<>(Role.class);

    static {
        MATRIX.put(Role.ADMIN, EnumSet.allOf(Permission.class));
        MATRIX.put(Role.TREASURER, EnumSet.of(
                Permission.HOUSEHOLD_VIEW,
                Permission.RESIDENT_VIEW,
                Permission.FEE_VIEW,
                Permission.PAYMENT_RECORD));
    }

    private PermissionMatrix() {
    }
    // <<< [S1-T45] kết thúc

    // >>> [S3-T12] bắt đầu: Thủ quỹ được xem thống kê thu phí (Quản trị đã có mọi quyền); ĐỀ XUẤT, chờ PO
    static {
        MATRIX.get(Role.TREASURER).add(Permission.REPORT_VIEW);
    }
    // <<< [S3-T12] kết thúc

    // >>> [S1-T47] bắt đầu: allows / permissionsOf: tra ma trận cho kiểm tra quyền
    public static boolean allows(Role role, Permission permission) {
        return MATRIX.get(role).contains(permission);
    }

    public static Set<Permission> permissionsOf(Role role) {
        return EnumSet.copyOf(MATRIX.get(role));
    }
    // <<< [S1-T47] kết thúc
}
