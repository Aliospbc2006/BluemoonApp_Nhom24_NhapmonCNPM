package vn.bluemoon.service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * [S1-T10][S1-T16][S1-T20][S1-T24] Dữ liệu nhập không hợp lệ. Mang theo lỗi theo từng trường (tên trường -> thông báo)
 * để giao diện hiển thị ngay cạnh trường đó (AC-US06-03, AC-US10, AC-US03).
 */
public class ValidationException extends RuntimeException {

    // >>> [S1-T10][S1-T16][S1-T20][S1-T24] bắt đầu: ngoại lệ dữ liệu không hợp lệ mang lỗi theo từng trường (dùng chung)
    private final Map<String, String> fieldErrors;

    public ValidationException(Map<String, String> fieldErrors) {
        super(String.join(" ", fieldErrors.values()));
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
    // <<< [S1-T10][S1-T16][S1-T20][S1-T24] kết thúc
}
