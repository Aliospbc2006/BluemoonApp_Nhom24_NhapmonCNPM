package vn.bluemoon.service;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import vn.bluemoon.model.PasswordHash;

/**
 * [S1-T07] Băm mật khẩu bằng PBKDF2-HMAC-SHA256 với muối ngẫu nhiên riêng cho mỗi tài khoản (AC-US02-01).
 * So sánh bằng hàm thời gian không đổi. Không bao giờ lưu hay ghi log mật khẩu gốc.
 */
public final class PasswordHasher {

    // >>> [S1-T07] bắt đầu: băm PBKDF2 có muối riêng, xác minh thời gian không đổi
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;

    private final int iterations;
    private final SecureRandom random = new SecureRandom();
    private final PasswordHash dummy;

    public PasswordHasher(int iterations) {
        this.iterations = iterations;
        this.dummy = hash("không-bao-giờ-được-dùng-để-đăng-nhập");
    }

    /** Băm mật khẩu với muối mới. */
    public PasswordHash hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        byte[] key = derive(password, salt, iterations);
        return new PasswordHash(Base64.getEncoder().encodeToString(salt), Base64.getEncoder().encodeToString(key),
                iterations);
    }

    /** Kiểm tra mật khẩu với bản băm đã lưu (dùng đúng số vòng lặp và muối đã lưu). */
    public boolean verify(String password, PasswordHash stored) {
        try {
            byte[] salt = Base64.getDecoder().decode(stored.salt());
            byte[] expected = Base64.getDecoder().decode(stored.hash());
            byte[] actual = derive(password, salt, stored.iterations());
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
    // <<< [S1-T07] kết thúc

    // >>> [S1-T10] bắt đầu: verifyAgainstDummy: tốn thời gian như thật khi tên đăng nhập không tồn tại
    /**
     * [S1-T10] Tốn thời gian tương đương một lần kiểm tra thật, dùng khi tên đăng nhập không tồn tại,
     * để không lộ tài khoản nào tồn tại qua thời gian phản hồi.
     */
    public void verifyAgainstDummy(String password) {
        verify(password, dummy);
    }
    // <<< [S1-T10] kết thúc

    // >>> [S1-T07] bắt đầu: derive: tính khóa PBKDF2
    private static byte[] derive(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Không băm được mật khẩu", e);
        } finally {
            spec.clearPassword();
        }
    }
    // <<< [S1-T07] kết thúc
}
