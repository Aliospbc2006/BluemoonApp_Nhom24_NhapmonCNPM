package vn.bluemoon.model;

/** [S1-T07] Kết quả băm mật khẩu: muối, giá trị băm (Base64) và số vòng lặp đã dùng. */
public record PasswordHash(String salt, String hash, int iterations) {
}
