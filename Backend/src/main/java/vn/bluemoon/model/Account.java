package vn.bluemoon.model;

import java.time.LocalDateTime;

/** [S1-T06][S1-T12][S1-T46] Tài khoản đăng nhập (bản ghi bảng accounts). */
public record Account(long id, String username, String fullName, Role role, PasswordHash password,  // [S1-T06][S1-T46] mã, tên đăng nhập, họ tên, vai trò, mật khẩu băm
                      int failedAttempts, LocalDateTime lockedUntil) {  // [S1-T12] số lần sai liên tiếp và thời điểm hết khóa
}
