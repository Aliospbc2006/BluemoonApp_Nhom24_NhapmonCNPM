package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.model.PasswordHash;

/** [S1-T07] Kiểm thử băm mật khẩu có muối (AC-US02-01). */
class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher(1000);

    @Test
    @DisplayName("AC-US02-01: băm khác mật khẩu gốc và xác minh đúng/sai")
    void ac_us02_01_hash_and_verify() {
        PasswordHash stored = hasher.hash("MatKhau#123");
        assertNotEquals("MatKhau#123", stored.hash());
        assertFalse(stored.hash().contains("MatKhau"));
        assertTrue(hasher.verify("MatKhau#123", stored));
        assertFalse(hasher.verify("MatKhau#124", stored));
        assertFalse(hasher.verify("", stored));
    }

    @Test
    @DisplayName("AC-US02-01: cùng mật khẩu nhưng muối khác nhau cho giá trị băm khác nhau")
    void ac_us02_01_salt_is_random() {
        PasswordHash a = hasher.hash("MatKhau#123");
        PasswordHash b = hasher.hash("MatKhau#123");
        assertNotEquals(a.salt(), b.salt());
        assertNotEquals(a.hash(), b.hash());
    }

    @Test
    @DisplayName("T07: số vòng lặp được lưu và dùng lại khi xác minh")
    void iterations_are_stored_with_hash() {
        PasswordHash stored = new PasswordHasher(2000).hash("abcdefgh");
        assertEquals(2000, stored.iterations());
        assertTrue(new PasswordHasher(1000).verify("abcdefgh", stored));
    }

    @Test
    @DisplayName("T07: bản băm hỏng không làm chương trình lỗi mà chỉ bị từ chối")
    void corrupted_hash_is_rejected() {
        assertFalse(hasher.verify("x", new PasswordHash("***", "***", 1000)));
    }
}
