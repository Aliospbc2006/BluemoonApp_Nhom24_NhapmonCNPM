package vn.bluemoon.service;

import vn.bluemoon.model.Role;

// >>> [S1-T10][S1-T46] bắt đầu: dữ liệu phiên (vai trò chụp lúc đăng nhập)
/**
 * [S1-T10][S1-T46] Phiên đăng nhập hiện tại. Vai trò được chụp lúc đăng nhập nên việc gán vai trò mới
 * có hiệu lực từ lần đăng nhập sau (AC-US05).
 */
public record Session(long accountId, String username, String fullName, Role role) {
// <<< [S1-T10][S1-T46] kết thúc

    // >>> [S1-T47] bắt đầu: can(): vai trò có được dùng chức năng này không
    /** [S1-T47] Vai trò của phiên có được phép dùng chức năng này không. */
    public boolean can(Permission permission) {
        return PermissionMatrix.allows(role, permission);
    }
    // <<< [S1-T47] kết thúc
}
