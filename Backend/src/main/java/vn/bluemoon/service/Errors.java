package vn.bluemoon.service;

import java.util.LinkedHashMap;
import java.util.Map;

/** [S1-T20][S1-T24] Bộ gom lỗi theo trường; ném ValidationException nếu có lỗi. Mỗi trường giữ lỗi đầu tiên. */
final class Errors {

    // >>> [S1-T20][S1-T24] bắt đầu: bộ gom lỗi theo trường (dùng chung)
    private final Map<String, String> map = new LinkedHashMap<>();

    void add(String field, String message) {
        map.putIfAbsent(field, message);
    }

    boolean isEmpty() {
        return map.isEmpty();
    }

    void throwIfAny() {
        if (!map.isEmpty()) {
            throw new ValidationException(map);
        }
    }
    // <<< [S1-T20][S1-T24] kết thúc
}
