# Database

Script cơ sở dữ liệu MySQL của BlueMoon.

## Nội dung (bổ sung theo từng sprint)

| Nhóm script | Khi nào | Task liên quan |
| --- | --- | --- |
| Tạo bảng tài khoản, hộ gia đình, nhân khẩu, biến động, tạm trú | Sprint 1 | `S1-T06`, `S1-T18`, `S1-T22`, `S1-T37`, `S1-T41` |
| Nạp tài khoản quản trị ban đầu | Sprint 1 | `S1-T08` |
| Dữ liệu trình diễn giả | Sprint 1 | `S1-T26` |
| Tạo bảng khoản thu, khoản phải thu, thanh toán | Sprint 2 | Xem sheet Sprint_2 của `Product_Backlog_Sprint_Plan.xlsx` |

## Quy tắc

- Mỗi script một việc, đặt tên theo thứ tự chạy (ví dụ `01_tai_khoan.sql`).
- Mật khẩu ban đầu không ghi trong script; ghi chú nơi đặt mật khẩu (file cấu hình cục bộ, đã nằm trong `.gitignore`).
- Chỉ dùng dữ liệu giả, không có dữ liệu cư dân thật.
- Bản database cuối cùng để nộp được xuất vào `../04 - Lap trinh/` khi bàn giao.
