package vn.bluemoon.service;

import java.nio.file.Path;

/** Kết quả một lần sao lưu: tệp đã tạo và tóm tắt nội dung (số bản ghi từng bảng, tổng số tiền đã thu). */
public record BackupResult(Path file, BackupSummary summary) {

    // >>> [S3-T22] bắt đầu: tên tệp ngắn gọn để thông báo
    /** Tên tệp (không kèm thư mục). */
    public String fileName() {
        return file.getFileName().toString();
    }
    // <<< [S3-T22] kết thúc
}
