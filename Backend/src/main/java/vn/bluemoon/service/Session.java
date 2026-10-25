package vn.bluemoon.service;

import vn.bluemoon.model.Role;

// >>> [S1-T10][S1-T46] bắt đầu: dữ liệu phiên (vai trò chụp lúc đăng nhập)
/**
 * [S1-T10][S1-T46] Phiên đăng nhập hiện tại. Vai trò được chụp lúc đăng nhập nên việc gán vai trò mới
 * có hiệu lực từ lần đăng nhập sau (AC-US05).
 */
public record Session(long accountId, String username, String fullName, Role role) {
// <<< [S1-T10][S1-T46] kết thúc

}
