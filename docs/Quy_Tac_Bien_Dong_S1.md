# Quy tắc biến động nhân khẩu – BẢN NHÁP, CHỜ PO XÁC NHẬN

> Đề xuất do người viết mã soạn theo yêu cầu của Scrum Master. **Chưa được Product Owner (Thanh Tuấn) xác nhận.** Mã nguồn đang dùng đúng các quy tắc này để chạy được; PO có quyền đổi.

## [S1-T36] Quy tắc biến động nhân khẩu (OQ-13)

| Loại | Ý nghĩa | Hệ quả theo **ngày hiệu lực** |
|---|---|---|
| Chuyển đến | Người mới chuyển vào hộ | Đang cư trú từ ngày hiệu lực |
| Sinh | Trẻ sinh ra trong hộ | Đang cư trú từ ngày hiệu lực |
| Chuyển đi | Người rời khỏi hộ | Đã rời đi từ ngày hiệu lực |
| Mất | Người qua đời | Đã rời đi từ ngày hiệu lực; không cho thêm biến động sau đó |

Quy tắc đang áp dụng trong mã (`ResidentStatusCalculator`, `MovementService`):

1. **Ngày hiệu lực là bắt buộc**, không được trước ngày sinh. Trạng thái suy ra theo ngày hiệu lực so với hôm nay; biến động ghi cho ngày tương lai **chưa** đổi trạng thái hôm nay.
2. Không chuyển đi hai lần liên tiếp, không "chuyển đến" khi đang cư trú; sau "chuyển đi" được "chuyển đến" lại.
3. Sau "mất" không ghi thêm biến động nào; "Mất" không ghi cho ngày tương lai.
4. **Không xóa, không sửa** biến động đã ghi; người rời đi vẫn nằm trong danh sách và lịch sử.
5. Biến động mới không được ghi lùi về trước biến động đầu tiên của nhân khẩu (tránh đảo trạng thái ban đầu).
6. Loại "Sinh" chỉ dùng khi thêm người mới bằng chức năng "Chuyển đến / sinh".
7. Nhân khẩu thêm trực tiếp (US-10, chưa có biến động) coi là đang cư trú nên không ghi "chuyển đến/sinh" cho họ.

**Câu hỏi còn mở cho PO:** có cần thêm loại "tách hộ / chuyển sang hộ khác" không (hiện chưa có).
