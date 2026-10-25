# Definition of Done và mẫu kết quả kiểm thử – BẢN NHÁP, CHỜ PO XÁC NHẬN

> Đề xuất do người viết mã soạn theo yêu cầu của Scrum Master. **Chưa được Product Owner (Thanh Tuấn) xác nhận.**

## [S1-T05] Definition of Done (Done khi…)

Một task chỉ được kéo sang "Done" khi **tất cả** các ý sau đúng:

- [ ] Mã (hoặc tài liệu) đã nằm trong Pull Request, **Task Reviewer** đã duyệt, đã merge bằng merge commit.
- [ ] Mã biên dịch được và `./mvnw test` không có test lỗi; test mới thêm cho hành vi mới.
- [ ] Mọi tiêu chí chấp nhận (AC) của story liên quan có ít nhất một test hoặc một bước thử bằng tay có ghi lại kết quả.
- [ ] Không có mật khẩu, khóa hay file cấu hình thật trong commit.
- [ ] Mỗi đoạn mã có chú thích `[S1-Txx]` đúng task.
- [ ] Trạng thái trên bảng dự án do **chính người làm** cập nhật; riêng "Done" của story cần **PO nghiệm thu** (S1-T52 đến S1-T54).

## Mẫu ghi kết quả kiểm thử cho mỗi task

| Mục | Ghi |
|---|---|
| Task / Story | |
| Ngày chạy | |
| Lệnh | `./mvnw test` hoặc các bước thử bằng tay |
| Môi trường | H2 (tự động) hay MySQL thật |
| Số test đạt / lỗi | |
| Người chạy | |
| Ghi chú / lỗi tìm thấy | |

Bản ghi tự động của Sprint 1 nằm ở `Ket_Qua_Kiem_Thu_S1.md`.
