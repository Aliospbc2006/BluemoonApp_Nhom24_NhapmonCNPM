# BlueMoon v1.0: Phần mềm quản lý chung cư (Nhóm 24, IT4080)

Repo nộp bài của Nhóm 24, môn Nhập môn Công nghệ phần mềm. Dự án xây dựng phần mềm desktop quản lý hộ gia đình, nhân khẩu và các khoản thu phí cho Ban quản trị chung cư BlueMoon (khách hàng giả định: Công ty ABC). Công nghệ: Java (ứng dụng desktop), cơ sở dữ liệu MySQL. Phạm vi và kế hoạch xem ở `01 - Tai lieu du an/2. Ke hoach du an phan mem/Project_Charter.pdf`.

## Nhóm thực hiện

| Thành viên | Vai trò | GitHub | Phụ trách chính |
| --- | --- | --- | --- |
| Thanh Tuấn | Product Owner | `GreentunaNTT` | Product Backlog, nghiệm thu, kế hoạch phát hiện yêu cầu |
| Châu Tuấn | Scrum Master | `Aliospbc2006` | Quản trị repo và bảng công việc, Project Charter, kiểm thử |
| Thành Nam | Developer | `vothanhnamnn` | Khung dự án, đăng nhập, phân quyền, biến động nhân khẩu |
| Đức Quang | Developer | `BlueKevin66-code` | Cơ sở dữ liệu, khóa tài khoản, Product Backlog và Sprint Plan |
| Mạnh Trường | Developer | `truonglm16375` | Hộ gia đình, đổi mật khẩu, báo cáo phỏng vấn, quản lý rủi ro |
| Tiến Thành | Developer | `thenggne` | Giao diện, As-Is/To-Be, WBS và Gantt Chart |

## Cấu trúc repo

| Thư mục | Nội dung |
| --- | --- |
| `01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/` | Kế hoạch phát hiện yêu cầu, biên bản phỏng vấn, báo cáo phỏng vấn, yêu cầu thô, As-Is/To-Be, Epic và User Story, Product Backlog và Sprint Plan, phân công thành viên |
| `01 - Tai lieu du an/2. Ke hoach du an phan mem/` | Project Charter, WBS, Gantt Chart, Kế hoạch quản lý rủi ro |
| `02 - Phan tich yeu cau/` | Tài liệu phân tích yêu cầu |
| `03 - Thiet ke/` | Tài liệu thiết kế |
| `Backend/` | Mã nguồn xử lý nghiệp vụ và truy cập dữ liệu (`src/main`, `src/test`, `sample-data`) |
| `Frontend/` | Mã nguồn giao diện người dùng (`src`, `public`) |
| `Database/` | Script MySQL: tạo bảng, nạp dữ liệu |
| `04 - Lap trinh/` | Gói nộp cuối kỳ: file nén mã nguồn và file database cuối cùng (xuất từ `Backend/`, `Frontend/`, `Database/`) |
| `05 - Kiem thu/` | Biên bản kiểm thử, hướng dẫn sử dụng và cài đặt |
| `06 - Ket qua BTL cuoi cung/` | Báo cáo tổng kết, slide bảo vệ |

## Quản lý công việc

Product Backlog, Sprint Backlog và danh sách task nằm trên bảng GitHub Project "BlueMoon v1.0 - Nhóm 24" của repo này (tab Projects), gồm 5 cột: Product Backlog, Sprint Backlog, Todo, Review, Done. Mỗi story và mỗi task là một Issue; tiêu đề có mã dạng `[US-xx]` và `[S1-Txx]`.

## Quy tắc làm việc

- Không push thẳng lên `main`. Mọi thay đổi đi qua nhánh và Pull Request.
- Tên nhánh: `docs/mo-ta`, `feature/US-xx-mo-ta`, `fix/mo-ta`, `chore/mo-ta`.
- Tên commit: `loại: mô tả ngắn [#số-issue]`, loại gồm `docs`, `feat`, `fix`, `test`, `chore`.
- Kéo `main` mới nhất về (`git pull origin main`) trước khi tạo nhánh và trước khi tạo PR, để giảm xung đột.
- Mỗi PR cần được một thành viên khác Approve. Người tạo PR không tự merge khi chưa có Approve. Scrum Master merge bằng "Create a merge commit".
- Xung đột do người tạo PR tự giải quyết; cần giúp thì nhờ Scrum Master.
- Không `force push` lên `main`.
- File mẫu của giảng viên giữ nguyên bản gốc, chỉ làm việc trên bản sao.
- File Excel và PDF là file nhị phân: mỗi file chỉ một người sửa tại một thời điểm.
- Không đưa mật khẩu, thông tin đăng nhập hay dữ liệu thật vào repo. Cấu hình kết nối cơ sở dữ liệu dùng file mẫu `*.example`.

## Cách chạy ứng dụng

Sẽ bổ sung khi có khung dự án (task `[S1-T02]`). Mỗi thư mục `Backend/`, `Frontend/`, `Database/` có README riêng. Khi hoàn thành, mục này gồm:

1. Yêu cầu cài đặt (phiên bản Java, MySQL, Node nếu dùng).
2. Tạo database: chạy các script trong `Database/` theo thứ tự.
3. Cấu hình kết nối: sao chép file mẫu `*.example` thành file cấu hình cục bộ và điền thông tin của máy bạn.
4. Chạy Backend, rồi chạy Frontend.
5. Tài khoản quản trị ban đầu và dữ liệu giả để dùng thử.
