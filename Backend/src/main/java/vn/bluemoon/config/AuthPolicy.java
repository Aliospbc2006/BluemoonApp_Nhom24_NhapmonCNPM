package vn.bluemoon.config;

import java.time.Duration;

/**
 * Các tham số chính sách đăng nhập / mật khẩu.
 *
 * <ul>
 *   <li>[S1-T12] maxFailedAttempts, lockDuration: giới hạn đăng nhập sai và thời gian khóa (đọc từ cấu hình).</li>
 *   <li>[S1-T16] minPasswordLength: độ dài tối thiểu của mật khẩu mới.</li>
 *   <li>[S1-T07] pbkdf2Iterations: số vòng lặp băm mật khẩu.</li>
 * </ul>
 */
public record AuthPolicy(int maxFailedAttempts, Duration lockDuration, int minPasswordLength, int pbkdf2Iterations) {

    public AuthPolicy {
        // >>> [S1-T12] bắt đầu: kiểm tra số lần sai tối đa và thời gian khóa
        if (maxFailedAttempts < 1) throw new IllegalArgumentException("auth.max-failed-attempts phải >= 1");
        if (lockDuration.isNegative() || lockDuration.isZero()) throw new IllegalArgumentException("auth.lock-minutes phải > 0");
        // <<< [S1-T12] kết thúc
        // >>> [S1-T16] bắt đầu: kiểm tra độ dài mật khẩu tối thiểu
        if (minPasswordLength < 1) throw new IllegalArgumentException("auth.min-password-length phải >= 1");
        // <<< [S1-T16] kết thúc
        // >>> [S1-T07] bắt đầu: kiểm tra số vòng lặp PBKDF2
        if (pbkdf2Iterations < 1) throw new IllegalArgumentException("auth.pbkdf2-iterations phải >= 1");
        // <<< [S1-T07] kết thúc
    }
}
