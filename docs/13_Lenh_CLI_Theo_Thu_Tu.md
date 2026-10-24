# Lệnh CLI theo thứ tự: Nhóm 24, BlueMoon

Làm từ trên xuống dưới: **nộp tài liệu trước, mã nguồn sau**. Mỗi mục chạy các lệnh theo thứ tự, mỗi dòng một lệnh, trong **PowerShell** (terminal mặc định của VS Code), từ gốc repo mới. Giải thích từng lệnh xem `10_Huong_Dan_Commit_GitHub.md`; mô tả task xem `12_Mo_Ta_Task_Theo_Sprint.md`. Đổi `D:/Bluemoon_Nhom24` thành vị trí thư mục trên máy bạn. Task `S1-T01`, `S1-T50`, `S1-T52` đến `S1-T55` không có lệnh: sản phẩm là kết quả ghi trên Issue nên mục của chúng chỉ ghi việc cần làm, người thực thi và người review.

## Nộp tài liệu

### 1. Châu Tuấn

Người thực thi: Châu Tuấn · Người review: Thanh Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/nop-chau-tuan
mkdir -Force "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Bien ban phong van"
mkdir -Force "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)"
mkdir -Force "01 - Tai lieu du an/2. Ke hoach du an phan mem"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Bien ban phong van/Thu_Quy_Interview.pdf" "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Bien ban phong van/"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Phan_Cong_Thanh_Vien.pdf" "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/2. Ke hoach du an phan mem/Project_Charter.pdf" "01 - Tai lieu du an/2. Ke hoach du an phan mem/"
git status
git add "01 - Tai lieu du an"
git commit -m "docs: nộp Thu_Quy_Interview.pdf, Phan_Cong_Thanh_Vien.pdf, Project_Charter.pdf (Châu Tuấn phụ trách)"
git push -u origin HEAD
gh pr create --base main --reviewer GreentunaNTT --fill --body "Châu Tuấn nộp Thu_Quy_Interview.pdf, Phan_Cong_Thanh_Vien.pdf, Project_Charter.pdf"
```

### 2. Thanh Tuấn

Người thực thi: Thanh Tuấn · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b docs/nop-thanh-tuan
mkdir -Force "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)"
mkdir -Force "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Bien ban phong van"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Requirement_Elicitation_Plan.pdf" "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Bien ban phong van/Ban_Quan_Tri_Interview.pdf" "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Bien ban phong van/"
git status
git add "01 - Tai lieu du an"
git commit -m "docs: nộp Requirement_Elicitation_Plan.pdf, Ban_Quan_Tri_Interview.pdf (Thanh Tuấn phụ trách)"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Thanh Tuấn nộp Requirement_Elicitation_Plan.pdf, Ban_Quan_Tri_Interview.pdf"
```

### 3. Thành Nam

Người thực thi: Thành Nam · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b docs/nop-thanh-nam
mkdir -Force "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Bien ban phong van"
mkdir -Force "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Bien ban phong van/Cu_Dan_Interview.pdf" "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Bien ban phong van/"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Epic_UserStory.xlsx" "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/"
git status
git add "01 - Tai lieu du an"
git commit -m "docs: nộp Cu_Dan_Interview.pdf, Epic_UserStory.xlsx (Thành Nam phụ trách)"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Thành Nam nộp Cu_Dan_Interview.pdf, Epic_UserStory.xlsx"
```

### 4. Đức Quang

Người thực thi: Đức Quang · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b docs/nop-duc-quang
mkdir -Force "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Bien ban phong van"
mkdir -Force "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Bien ban phong van/Co_Quan_Chuc_Nang_Interview.pdf" "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Bien ban phong van/"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Product_Backlog_Sprint_Plan.xlsx" "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/"
git status
git add "01 - Tai lieu du an"
git commit -m "docs: nộp Co_Quan_Chuc_Nang_Interview.pdf, Product_Backlog_Sprint_Plan.xlsx (Đức Quang phụ trách)"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Đức Quang nộp Co_Quan_Chuc_Nang_Interview.pdf, Product_Backlog_Sprint_Plan.xlsx"
```

### 5. Mạnh Trường

Người thực thi: Mạnh Trường · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b docs/nop-manh-truong
mkdir -Force "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)"
mkdir -Force "01 - Tai lieu du an/2. Ke hoach du an phan mem"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Interview_Report.pdf" "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/Raw_Requirements.xlsx" "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/2. Ke hoach du an phan mem/Risk_Management.xlsx" "01 - Tai lieu du an/2. Ke hoach du an phan mem/"
git status
git add "01 - Tai lieu du an"
git commit -m "docs: nộp Interview_Report.pdf, Raw_Requirements.xlsx, Risk_Management.xlsx (Mạnh Trường phụ trách)"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Mạnh Trường nộp Interview_Report.pdf, Raw_Requirements.xlsx, Risk_Management.xlsx"
```

### 6. Tiến Thành

Người thực thi: Tiến Thành · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/nop-tien-thanh
mkdir -Force "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)"
mkdir -Force "01 - Tai lieu du an/2. Ke hoach du an phan mem"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/AsIs_ToBe.pdf" "01 - Tai lieu du an/1. Ke hoach phat hieu yeu cau BTL (Elicitation)/"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/2. Ke hoach du an phan mem/WBS.xlsx" "01 - Tai lieu du an/2. Ke hoach du an phan mem/"
cp "D:/Bluemoon_Nhom24/references/01 - Tai lieu du an/2. Ke hoach du an phan mem/Gantt_Chart.xlsx" "01 - Tai lieu du an/2. Ke hoach du an phan mem/"
git status
git add "01 - Tai lieu du an"
git commit -m "docs: nộp AsIs_ToBe.pdf, WBS.xlsx, Gantt_Chart.xlsx (Tiến Thành phụ trách)"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Tiến Thành nộp AsIs_ToBe.pdf, WBS.xlsx, Gantt_Chart.xlsx"
```

## Sprint 1

### S1-T01 (#43)

Người thực thi: Châu Tuấn · Người review: Thanh Tuấn

Không có lệnh CLI. Việc cần làm: Thiết lập repository dùng chung với nhánh main, quy tắc đặt tên nhánh và mẫu pull request (docs/02, mục 7).

Đã làm ở PR #192 (chờ duyệt và merge); khi PR merge thì Issue tự đóng.

### S1-T02 (#44)

Người thực thi: Thành Nam · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t02-tao-khung-du-an
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/01_S1-T02/*" .
git status
git add .
git commit -m "S1-T02: Tạo khung dự án desktop Java với các package cho màn hình, service và truy cập dữ liệu [#44]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #44"
```

### S1-T03 (#45)

Người thực thi: Đức Quang · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t03-chuan-bi-mau-cau
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/02_S1-T03/*" .
git status
git add .
git commit -m "S1-T03: Chuẩn bị mẫu cấu hình kết nối MySQL (không chứa thông tin đăng nhập thật) và quy tắc đặt tên cho các script schema [#45]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #45"
```

### S1-T04 (#46)

Người thực thi: Tiến Thành · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t04-xay-dung-cua-so
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/03_S1-T04/*" .
git status
git add .
git commit -m "S1-T04: Xây dựng cửa sổ chính với menu điều hướng và các vùng giữ chỗ trống cho Hộ gia đình, Nhân khẩu, Khoản thu, Tìm kiếm và Thống kê [#46]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #46"
```

### S1-T05 (#47)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s1-t05-hoan-thien-danh-sach
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/04_S1-T05/*" .
git status
git add .
git commit -m "S1-T05: Hoàn thiện danh sách kiểm Definition of Done cho các task code và mẫu bản ghi kết quả kiểm thử [#47]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #47"
```

### S1-T06 (#2)

Người thực thi: Đức Quang · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t06-tao-bang-tai-khoan
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/05_S1-T06/*" .
git status
git add .
git commit -m "S1-T06: Tạo bảng tài khoản (tên đăng nhập, mã băm mật khẩu, vai trò, cờ hoạt động) cùng script SQL [#2]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #2"
```

### S1-T07 (#48)

Người thực thi: Thành Nam · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t07-cai-dat-tien-ich
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/06_S1-T07/*" .
git status
git add .
git commit -m "S1-T07: Cài đặt tiện ích băm mật khẩu có salt và kiểm tra mật khẩu [#48]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #48"
```

### S1-T08 (#49)

Người thực thi: Đức Quang · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t08-nap-san-tai-khoan
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/07_S1-T08/*" .
git status
git add .
git commit -m "S1-T08: Nạp sẵn tài khoản quản trị ban đầu từ một cấu hình cục bộ để không commit mật khẩu nào [#49]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #49"
```

### S1-T09 (#50)

Người thực thi: Tiến Thành · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t09-xay-dung-man-hinh
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/08_S1-T09/*" .
git status
git add .
git commit -m "S1-T09: Xây dựng màn hình đăng nhập (tên đăng nhập, mật khẩu, nút đăng nhập) với nhãn tiếng Việt [#50]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #50"
```

### S1-T10 (#51)

Người thực thi: Thành Nam · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t10-cai-dat-viec-kiem
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/09_S1-T10/*" .
git status
git add .
git commit -m "S1-T10: Cài đặt việc kiểm tra thông tin đăng nhập, một thông báo lỗi chung cho mọi trường hợp thất bại và việc chặn mọi màn hình quản lý trước khi đăng nhập [#51]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #51"
```

### S1-T11 (#52)

Người thực thi: Châu Tuấn · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t11-viet-va-chay-test
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/10_S1-T11/*" .
git status
git add .
git commit -m "S1-T11: Viết và chạy test case cho AC-US01-01..03 và ghi lại kết quả [#52]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #52"
```

### S1-T12 (#53)

Người thực thi: Đức Quang · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t12-dem-so-lan-dang
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/11_S1-T12/*" .
git status
git add .
git commit -m "S1-T12: Đếm số lần đăng nhập sai liên tiếp của từng tài khoản và khóa tài khoản trong một khoảng thời gian sau khi đạt giới hạn [#53]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #53"
```

### S1-T13 (#54)

Người thực thi: Châu Tuấn · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t13-kiem-tra-trong-co
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/12_S1-T13/*" .
git status
git add .
git commit -m "S1-T13: Kiểm tra trong cơ sở dữ liệu rằng không có mật khẩu nào đọc được và các thông báo đăng nhập sai không tiết lộ gì về tài khoản [#54]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #54"
```

### S1-T14 (#55)

Người thực thi: Mạnh Trường · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t14-viet-va-chay-test
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/13_S1-T14/*" .
git status
git add .
git commit -m "S1-T14: Viết và chạy test case cho AC-US02-01..03 (lưu mã băm, khóa, mở khóa) [#55]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #55"
```

### S1-T15 (#56)

Người thực thi: Tiến Thành · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t15-xay-dung-form-doi
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/14_S1-T15/*" .
git status
git add .
git commit -m "S1-T15: Xây dựng form đổi mật khẩu (mật khẩu hiện tại, mật khẩu mới và xác nhận mật khẩu mới) [#56]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #56"
```

### S1-T16 (#57)

Người thực thi: Mạnh Trường · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t16-cai-dat-viec-kiem
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/15_S1-T16/*" .
git status
git add .
git commit -m "S1-T16: Cài đặt việc kiểm tra mật khẩu hiện tại và quy tắc mật khẩu, và cập nhật mã băm đã lưu [#57]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #57"
```

### S1-T17 (#58)

Người thực thi: Châu Tuấn · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t17-viet-va-chay-test
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/16_S1-T17/*" .
git status
git add .
git commit -m "S1-T17: Viết và chạy test case cho trường hợp sai mật khẩu hiện tại, vi phạm quy tắc và thành công [#58]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #58"
```

### S1-T18 (#59)

Người thực thi: Mạnh Trường · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t18-thiet-ke-bang-ho
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/17_S1-T18/*" .
git status
git add .
git commit -m "S1-T18: Thiết kế bảng hộ gia đình (số căn hộ duy nhất, chủ hộ, diện tích, liên hệ, trạng thái) và viết script cho bảng [#59]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #59"
```

### S1-T19 (#60)

Người thực thi: Tiến Thành · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t19-xay-dung-form-them
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/18_S1-T19/*" .
git status
git add .
git commit -m "S1-T19: Xây dựng form thêm hộ gia đình [#60]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #60"
```

### S1-T20 (#61)

Người thực thi: Mạnh Trường · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t20-cai-dat-viec-kiem
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/19_S1-T20/*" .
git status
git add .
git commit -m "S1-T20: Cài đặt việc kiểm tra dữ liệu (trường bắt buộc, diện tích dương, số căn hộ duy nhất) và lưu hộ gia đình [#61]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #61"
```

### S1-T21 (#62)

Người thực thi: Thanh Tuấn · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t21-viet-va-chay-test
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/20_S1-T21/*" .
git status
git add .
git commit -m "S1-T21: Viết và chạy test case cho AC-US06-01..03 [#62]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #62"
```

### S1-T22 (#63)

Người thực thi: Đức Quang · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t22-thiet-ke-bang-nhan
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/21_S1-T22/*" .
git status
git add .
git commit -m "S1-T22: Thiết kế bảng nhân khẩu (họ tên, ngày sinh, giới tính, quan hệ với chủ hộ, số giấy tờ tùy chọn, trạng thái) liên kết với một hộ gia đình [#63]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #63"
```

### S1-T23 (#64)

Người thực thi: Tiến Thành · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t23-xay-dung-form-them
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/22_S1-T23/*" .
git status
git add .
git commit -m "S1-T23: Xây dựng form thêm nhân khẩu [#64]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #64"
```

### S1-T24 (#65)

Người thực thi: Đức Quang · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t24-cai-dat-viec-kiem
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/23_S1-T24/*" .
git status
git add .
git commit -m "S1-T24: Cài đặt việc kiểm tra dữ liệu (trường bắt buộc, số giấy tờ tùy chọn) và lưu nhân khẩu vào một hộ gia đình [#65]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #65"
```

### S1-T25 (#66)

Người thực thi: Thanh Tuấn · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t25-viet-va-chay-test
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/24_S1-T25/*" .
git status
git add .
git commit -m "S1-T25: Viết và chạy test case cho AC-US10-01..03 [#66]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #66"
```

### S1-T26 (#67)

Người thực thi: Mạnh Trường · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t26-viet-script-tao-bo
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/25_S1-T26/*" .
git status
git add .
git commit -m "S1-T26: Viết script tạo bộ dữ liệu trình diễn giả (hộ gia đình và nhân khẩu chỉ dùng tên tự đặt) [#67]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #67"
```

### S1-T27 (#68)

Người thực thi: Tiến Thành · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t27-xay-dung-man-hinh
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/26_S1-T27/*" .
git status
git add .
git commit -m "S1-T27: Xây dựng màn hình chi tiết hộ gia đình với danh sách nhân khẩu và thông báo khi danh sách rỗng [#68]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #68"
```

### S1-T28 (#69)

Người thực thi: Mạnh Trường · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t28-cai-dat-viec-tai
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/27_S1-T28/*" .
git status
git add .
git commit -m "S1-T28: Cài đặt việc tải một hộ gia đình cùng các nhân khẩu của hộ [#69]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #69"
```

### S1-T29 (#70)

Người thực thi: Châu Tuấn · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t29-viet-va-chay-test
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/28_S1-T29/*" .
git status
git add .
git commit -m "S1-T29: Viết và chạy test case cho AC-US07-01..02 [#70]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #70"
```

### S1-T30 (#71)

Người thực thi: Thành Nam · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t30-xay-dung-form-sua
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/29_S1-T30/*" .
git status
git add .
git commit -m "S1-T30: Xây dựng form sửa hộ gia đình [#71]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #71"
```

### S1-T31 (#72)

Người thực thi: Mạnh Trường · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t31-cai-dat-viec-kiem
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/30_S1-T31/*" .
git status
git add .
git commit -m "S1-T31: Cài đặt việc kiểm tra và lưu diện tích, chủ hộ hoặc thông tin liên hệ đã sửa, và ghi lại ảnh hưởng đến các khoản phải thu sau này (OQ-14) [#72]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #72"
```

### S1-T32 (#73)

Người thực thi: Thanh Tuấn · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t32-viet-va-chay-test
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/31_S1-T32/*" .
git status
git add .
git commit -m "S1-T32: Viết và chạy test case cho AC-US08-01..03 [#73]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #73"
```

### S1-T33 (#74)

Người thực thi: Tiến Thành · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t33-xay-dung-form-sua
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/32_S1-T33/*" .
git status
git add .
git commit -m "S1-T33: Xây dựng form sửa nhân khẩu [#74]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #74"
```

### S1-T34 (#75)

Người thực thi: Thành Nam · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t34-cai-dat-viec-kiem
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/33_S1-T34/*" .
git status
git add .
git commit -m "S1-T34: Cài đặt việc kiểm tra và lưu thay đổi của nhân khẩu, không cung cấp thao tác xóa [#75]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #75"
```

### S1-T35 (#76)

Người thực thi: Châu Tuấn · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t35-viet-va-chay-test
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/34_S1-T35/*" .
git status
git add .
git commit -m "S1-T35: Viết và chạy test case cho AC-US11-01..03 [#76]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #76"
```

### S1-T36 (#77)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t36-thong-nhat-voi-po
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/35_S1-T36/*" .
git status
git add .
git commit -m "S1-T36: Thống nhất với PO các loại biến động và quy tắc (chuyển đến, chuyển đi, sinh, mất) và ghi lại các điểm còn mở của OQ-13 [#77]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #77"
```

### S1-T37 (#78)

Người thực thi: Mạnh Trường · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t37-thiet-ke-bang-bien
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/36_S1-T37/*" .
git status
git add .
git commit -m "S1-T37: Thiết kế bảng biến động và quy tắc trạng thái nhân khẩu thay đổi theo ngày hiệu lực [#78]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #78"
```

### S1-T38 (#79)

Người thực thi: Tiến Thành · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t38-xay-dung-form-bien
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/37_S1-T38/*" .
git status
git add .
git commit -m "S1-T38: Xây dựng form biến động (loại, ngày, lý do) [#79]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #79"
```

### S1-T39 (#80)

Người thực thi: Thành Nam · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t39-cai-dat-viec-luu
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/38_S1-T39/*" .
git status
git add .
git commit -m "S1-T39: Cài đặt việc lưu biến động và cập nhật trạng thái nhân khẩu theo ngày hiệu lực [#80]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #80"
```

### S1-T40 (#81)

Người thực thi: Đức Quang · Người review: Thanh Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t40-viet-va-chay-test
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/39_S1-T40/*" .
git status
git add .
git commit -m "S1-T40: Viết và chạy test case cho từng loại biến động và cho biến động có ngày trong tương lai [#81]"
git push -u origin HEAD
gh pr create --base main --reviewer GreentunaNTT --fill --body "Closes #81"
```

### S1-T41 (#82)

Người thực thi: Đức Quang · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t41-them-cac-truong-tam
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/40_S1-T41/*" .
git status
git add .
git commit -m "S1-T41: Thêm các trường tạm trú và tạm vắng (loại, ngày bắt đầu, ngày kết thúc, lý do) vào mô hình dữ liệu [#82]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #82"
```

### S1-T42 (#83)

Người thực thi: Tiến Thành · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t42-xay-dung-form-tam
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/41_S1-T42/*" .
git status
git add .
git commit -m "S1-T42: Xây dựng form tạm trú và tạm vắng [#83]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #83"
```

### S1-T43 (#84)

Người thực thi: Thành Nam · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t43-cai-dat-viec-luu
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/42_S1-T43/*" .
git status
git add .
git commit -m "S1-T43: Cài đặt việc lưu khoảng thời gian và đánh dấu các khoảng đã hết hạn trong danh sách nhân khẩu [#84]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #84"
```

### S1-T44 (#85)

Người thực thi: Thanh Tuấn · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t44-viet-va-chay-test
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/43_S1-T44/*" .
git status
git add .
git commit -m "S1-T44: Viết và chạy test case cho AC-US14-01..03 [#85]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #85"
```

### S1-T45 (#86)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t45-thong-nhat-voi-po
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/44_S1-T45/*" .
git status
git add .
git commit -m "S1-T45: Thống nhất với PO danh sách vai trò và ma trận vai trò – chức năng, và ghi lại các điểm còn mở của OQ-04 [#86]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #86"
```

### S1-T46 (#87)

Người thực thi: Đức Quang · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t46-them-vai-tro-vao
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/45_S1-T46/*" .
git status
git add .
git commit -m "S1-T46: Thêm vai trò vào tài khoản và thao tác của quản trị viên để gán vai trò [#87]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #87"
```

### S1-T47 (#88)

Người thực thi: Thành Nam · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t47-cai-dat-viec-kiem
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/46_S1-T47/*" .
git status
git add .
git commit -m "S1-T47: Cài đặt việc kiểm tra quyền, quyết định vai trò nào được dùng chức năng nào [#88]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #88"
```

### S1-T48 (#89)

Người thực thi: Tiến Thành · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t48-ap-dung-viec-kiem
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/47_S1-T48/*" .
git status
git add .
git commit -m "S1-T48: Áp dụng việc kiểm tra quyền cho các màn hình hộ gia đình, nhân khẩu và biến động, và ẩn các mục menu mà vai trò không được dùng [#89]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #89"
```

### S1-T49 (#90)

Người thực thi: Châu Tuấn · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t49-viet-va-chay-test
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/48_S1-T49/*" .
git status
git add .
git commit -m "S1-T49: Viết và chạy test case cho từng ô bị cấm của ma trận vai trò trên các màn hình Sprint 1 [#90]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #90"
```

### S1-T51 (#92)

Người thực thi: Thành Nam · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s1-t51-sua-cac-loi-tim
cp -r "D:/Bluemoon_Nhom24/sprint1_steps/49_S1-T51/*" .
git status
git add .
git commit -m "S1-T51: Sửa các lỗi tìm thấy trong lần kiểm tra từ đầu đến cuối của Sprint 1 và trong các buổi rà soát task [#92]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #92"
```

### S1-T50 (#91)

Người thực thi: Châu Tuấn · Người review: Thanh Tuấn

Không có lệnh CLI. Việc cần làm: Chạy kiểm tra từ đầu đến cuối trên bộ dữ liệu trình diễn: đăng nhập, thêm hộ gia đình và nhân khẩu, ghi nhận biến động và tạm trú; ghi lại lỗi.

Ghi kết quả bằng bình luận trên Issue #91, không mở PR. Làm sau khi ứng dụng chạy được trên MySQL thật.

### S1-T52 (#93)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

Không có lệnh CLI. Việc cần làm: PO nghiệm thu US-01, US-02, US-03 và US-05 theo Acceptance Criteria của từng story.

Ghi kết quả bằng bình luận trên Issue #93, không mở PR. Chỉ Product Owner làm, không ai làm thay.

### S1-T53 (#94)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

Không có lệnh CLI. Việc cần làm: PO nghiệm thu US-06, US-07, US-08, US-10 và US-11 theo Acceptance Criteria của từng story.

Ghi kết quả bằng bình luận trên Issue #94, không mở PR. Chỉ Product Owner làm, không ai làm thay.

### S1-T54 (#95)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

Không có lệnh CLI. Việc cần làm: PO nghiệm thu US-12 và US-14 theo Acceptance Criteria của từng story.

Ghi kết quả bằng bình luận trên Issue #95, không mở PR. Chỉ Product Owner làm, không ai làm thay.

### S1-T55 (#96)

Người thực thi: Châu Tuấn · Người review: Thanh Tuấn

Không có lệnh CLI. Việc cần làm: Chuẩn bị buổi demo cho Sprint 1 Review và cập nhật bảng công việc với những gì đã đạt Done.

Ghi kết quả bằng bình luận trên Issue #96, không mở PR.

## Sprint 2

### S2-T01 (#97)

Người thực thi: Đức Quang · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t01-thiet-ke-bang-khoan
git status
git add .
git commit -m "S2-T01: Thiết kế bảng khoản thu (tên, loại bắt buộc hay tự nguyện, kỳ hoặc đợt, đơn giá hoặc số tiền, hạn nộp, trạng thái) và viết script cho bảng [#97]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #97"
```

### S2-T02 (#98)

Người thực thi: Tiến Thành · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t02-xay-dung-form-tao
git status
git add .
git commit -m "S2-T02: Xây dựng form tạo khoản thu có các trường thay đổi theo loại khoản thu [#98]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #98"
```

### S2-T03 (#99)

Người thực thi: Thành Nam · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t03-cai-dat-viec-kiem
git status
git add .
git commit -m "S2-T03: Cài đặt việc kiểm tra dữ liệu theo loại khoản thu và chặn khoản thu trùng trong cùng kỳ [#99]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #99"
```

### S2-T04 (#100)

Người thực thi: Mạnh Trường · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t04-viet-va-chay-test
git status
git add .
git commit -m "S2-T04: Viết và chạy test case cho AC-US16-01..04 [#100]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #100"
```

### S2-T05 (#101)

Người thực thi: Mạnh Trường · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t05-them-quan-ly-phien
git status
git add .
git commit -m "S2-T05: Thêm quản lý phiên bản đơn giá để các khoản phải thu đã tạo giữ nguyên đơn giá lúc được tạo [#101]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #101"
```

### S2-T06 (#102)

Người thực thi: Tiến Thành · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t06-xay-dung-form-sua
git status
git add .
git commit -m "S2-T06: Xây dựng form sửa khoản thu kèm thao tác vô hiệu hóa [#102]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #102"
```

### S2-T07 (#103)

Người thực thi: Thành Nam · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t07-cai-dat-viec-doi
git status
git add .
git commit -m "S2-T07: Cài đặt việc đổi giá hoặc hạn nộp, dừng một khoản thu và chặn xóa khoản thu đã được sử dụng [#103]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #103"
```

### S2-T08 (#104)

Người thực thi: Châu Tuấn · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t08-viet-va-chay-test
git status
git add .
git commit -m "S2-T08: Viết và chạy test case cho AC-US17-01..03 [#104]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #104"
```

### S2-T09 (#105)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t09-thong-nhat-voi-po
git status
git add .
git commit -m "S2-T09: Thống nhất với PO quy tắc làm tròn VND và ghi vào phần ghi chú AC (hiện chưa chốt) [#105]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #105"
```

### S2-T10 (#106)

Người thực thi: Mạnh Trường · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t10-thiet-ke-bang-khoan
git status
git add .
git commit -m "S2-T10: Thiết kế bảng khoản phải thu (hộ, khoản thu, số tiền phải đóng, diện tích đã lưu, đơn giá và cách làm tròn) [#106]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #106"
```

### S2-T11 (#107)

Người thực thi: Mạnh Trường · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t11-cai-dat-phep-tinh
git status
git add .
git commit -m "S2-T11: Cài đặt phép tính số tiền diện tích × đơn giá với cách làm tròn đã thống nhất [#107]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #107"
```

### S2-T12 (#108)

Người thực thi: Đức Quang · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t12-cai-dat-viec-chong
git status
git add .
git commit -m "S2-T12: Cài đặt việc chống trùng cho cùng khoản thu và kỳ [#108]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #108"
```

### S2-T13 (#109)

Người thực thi: Tiến Thành · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t13-xay-dung-man-hinh
git status
git add .
git commit -m "S2-T13: Xây dựng màn hình tạo khoản phải thu, liệt kê các hộ có diện tích không hợp lệ [#109]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #109"
```

### S2-T14 (#110)

Người thực thi: Châu Tuấn · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t14-viet-va-chay-test
git status
git add .
git commit -m "S2-T14: Viết và chạy test case cho AC-US19-01..03 trên bộ dữ liệu trình diễn [#110]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #110"
```

### S2-T15 (#111)

Người thực thi: Tiến Thành · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t15-xay-dung-man-hinh
git status
git add .
git commit -m "S2-T15: Xây dựng màn hình diễn giải (diện tích × đơn giá = số tiền phải đóng) cho khoản phải thu của một hộ [#111]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #111"
```

### S2-T16 (#112)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t16-viet-va-chay-test
git status
git add .
git commit -m "S2-T16: Viết và chạy test case cho AC-US20-01..02 [#112]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #112"
```

### S2-T17 (#113)

Người thực thi: Thành Nam · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t17-thiet-ke-bang-thanh
git status
git add .
git commit -m "S2-T17: Thiết kế bảng thanh toán (hộ, khoản thu, số tiền, ngày, hình thức, người ghi nhận) [#113]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #113"
```

### S2-T18 (#114)

Người thực thi: Tiến Thành · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t18-xay-dung-form-ghi
git status
git add .
git commit -m "S2-T18: Xây dựng form ghi nhận thanh toán (hộ, khoản thu, số tiền, ngày, hình thức) [#114]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #114"
```

### S2-T19 (#115)

Người thực thi: Thành Nam · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t19-cai-dat-viec-kiem
git status
git add .
git commit -m "S2-T19: Cài đặt việc kiểm tra hộ, khoản thu và số tiền, và lưu một thanh toán [#115]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #115"
```

### S2-T20 (#116)

Người thực thi: Đức Quang · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t20-cai-dat-trang-thai
git status
git add .
git commit -m "S2-T20: Cài đặt trạng thái thanh toán của một khoản thu cho một hộ sau mỗi lần thanh toán [#116]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #116"
```

### S2-T21 (#117)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t21-kiem-tra-viec-ghi
git status
git add .
git commit -m "S2-T21: Kiểm tra việc ghi nhận một thanh toán cần bao nhiêu bước, so với mục tiêu 5 bước (NFR-007.4) và ghi chú các cải tiến [#117]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #117"
```

### S2-T22 (#118)

Người thực thi: Châu Tuấn · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t22-viet-va-chay-test
git status
git add .
git commit -m "S2-T22: Viết và chạy test case cho AC-US22-01..04 [#118]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #118"
```

### S2-T23 (#119)

Người thực thi: Mạnh Trường · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t23-ho-tro-nhieu-thanh
git status
git add .
git commit -m "S2-T23: Hỗ trợ nhiều thanh toán cho một khoản phải thu và tính số tiền còn lại [#119]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #119"
```

### S2-T24 (#120)

Người thực thi: Tiến Thành · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t24-them-trang-thai-dong
git status
git add .
git commit -m "S2-T24: Thêm trạng thái Đóng một phần vào phép tính trạng thái và các màn hình [#120]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #120"
```

### S2-T25 (#121)

Người thực thi: Đức Quang · Người review: Thanh Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t25-viet-va-chay-test
git status
git add .
git commit -m "S2-T25: Viết và chạy test case cho AC-US23-01..03 [#121]"
git push -u origin HEAD
gh pr create --base main --reviewer GreentunaNTT --fill --body "Closes #121"
```

### S2-T26 (#122)

Người thực thi: Đức Quang · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t26-cho-phep-nhap-so
git status
git add .
git commit -m "S2-T26: Cho phép nhập số tiền dương bất kỳ cho khoản thu tự nguyện và coi đó là khoản không phải nợ trong các phép tính [#122]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #122"
```

### S2-T27 (#123)

Người thực thi: Mạnh Trường · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t27-loai-cac-khoan-thu
git status
git add .
git commit -m "S2-T27: Loại các khoản thu tự nguyện khỏi các phép tính nợ và chưa đóng [#123]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #123"
```

### S2-T28 (#124)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t28-viet-va-chay-test
git status
git add .
git commit -m "S2-T28: Viết và chạy test case cho AC-US21-01..03 [#124]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #124"
```

### S2-T29 (#125)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t29-thong-nhat-voi-po
git status
git add .
git commit -m "S2-T29: Thống nhất với PO việc một thanh toán được sửa hoặc hủy làm thay đổi trạng thái khoản thu như thế nào (OQ-14) [#125]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #125"
```

### S2-T30 (#126)

Người thực thi: Thành Nam · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t30-them-trang-thai-da
git status
git add .
git commit -m "S2-T30: Thêm trạng thái Đã hủy và trường lý do, và giữ lại giá trị cũ của thanh toán đã sửa [#126]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #126"
```

### S2-T31 (#127)

Người thực thi: Tiến Thành · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t31-xay-dung-cac-thao
git status
git add .
git commit -m "S2-T31: Xây dựng các thao tác sửa và hủy trên lịch sử thanh toán [#127]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #127"
```

### S2-T32 (#128)

Người thực thi: Mạnh Trường · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t32-cai-dat-viec-tinh
git status
git add .
git commit -m "S2-T32: Cài đặt việc tính lại trạng thái khoản thu sau khi sửa hoặc hủy [#128]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #128"
```

### S2-T33 (#129)

Người thực thi: Đức Quang · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t33-viet-va-chay-test
git status
git add .
git commit -m "S2-T33: Viết và chạy test case cho AC-US26-01..04 [#129]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #129"
```

### S2-T34 (#130)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t34-thong-nhat-voi-po
git status
git add .
git commit -m "S2-T34: Thống nhất với PO mẫu biên lai (OQ-06): các trường và định dạng VND [#130]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #130"
```

### S2-T35 (#131)

Người thực thi: Đức Quang · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t35-tao-bien-lai-in
git status
git add .
git commit -m "S2-T35: Tạo biên lai in được cho một thanh toán và đánh dấu rõ thanh toán đã hủy [#131]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #131"
```

### S2-T36 (#132)

Người thực thi: Châu Tuấn · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t36-viet-va-chay-test
git status
git add .
git commit -m "S2-T36: Viết và chạy test case cho AC-US25-01 và AC-US25-03 [#132]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #132"
```

### S2-T37 (#133)

Người thực thi: Tiến Thành · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t37-xay-dung-danh-sach
git status
git add .
git commit -m "S2-T37: Xây dựng danh sách tài khoản và form tạo tài khoản (tên đăng nhập, vai trò, mật khẩu ban đầu) [#133]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #133"
```

### S2-T38 (#134)

Người thực thi: Đức Quang · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t38-cai-dat-viec-tao
git status
git add .
git commit -m "S2-T38: Cài đặt việc tạo tài khoản, từ chối tên đăng nhập trùng và vô hiệu hóa thay vì xóa [#134]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #134"
```

### S2-T39 (#135)

Người thực thi: Mạnh Trường · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t39-cai-dat-thao-tac
git status
git add .
git commit -m "S2-T39: Cài đặt thao tác của quản trị viên đặt mật khẩu mới cho người dùng quên mật khẩu [#135]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #135"
```

### S2-T40 (#136)

Người thực thi: Châu Tuấn · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t40-viet-va-chay-test
git status
git add .
git commit -m "S2-T40: Viết và chạy test case cho AC-US41-01..04 [#136]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #136"
```

### S2-T41 (#137)

Người thực thi: Mạnh Trường · Người review: Thanh Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t41-chay-kiem-tra-tu
git status
git add .
git commit -m "S2-T41: Chạy kiểm tra từ đầu đến cuối trên bộ dữ liệu trình diễn: tạo khoản thu, tạo khoản phải thu, ghi nhận thanh toán một phần rồi thanh toán đủ, hủy một thanh toán và in biên lai; ghi lại lỗi [#137]"
git push -u origin HEAD
gh pr create --base main --reviewer GreentunaNTT --fill --body "Closes #137"
```

### S2-T42 (#138)

Người thực thi: Thành Nam · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t42-sua-cac-loi-tim
git status
git add .
git commit -m "S2-T42: Sửa các lỗi tìm thấy trong lần kiểm tra từ đầu đến cuối của Sprint 2 và trong các buổi rà soát task [#138]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #138"
```

### S2-T43 (#139)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t43-po-nghiem-thu-us
git status
git add .
git commit -m "S2-T43: PO nghiệm thu US-16, US-17, US-19 và US-20 theo Acceptance Criteria của từng story [#139]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #139"
```

### S2-T44 (#140)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t44-po-nghiem-thu-us
git status
git add .
git commit -m "S2-T44: PO nghiệm thu US-21, US-22 và US-23 theo Acceptance Criteria của từng story [#140]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #140"
```

### S2-T45 (#141)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s2-t45-po-nghiem-thu-us
git status
git add .
git commit -m "S2-T45: PO nghiệm thu US-25, US-26 và US-41 theo Acceptance Criteria của từng story [#141]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #141"
```

### S2-T46 (#142)

Người thực thi: Châu Tuấn · Người review: Thanh Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b feature/s2-t46-chuan-bi-buoi-demo
git status
git add .
git commit -m "S2-T46: Chuẩn bị buổi demo cho Sprint 2 Review và cập nhật bảng công việc với những gì đã đạt Done [#142]"
git push -u origin HEAD
gh pr create --base main --reviewer GreentunaNTT --fill --body "Closes #142"
```

## Sprint 3

### S3-T01 (#143)

Người thực thi: Tiến Thành · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t01-xay-dung-o-tim
git status
git add .
git commit -m "S3-T01: Xây dựng ô tìm kiếm hộ gia đình và danh sách kết quả, gồm cả chế độ xem tất cả hộ theo thứ tự số căn hộ [#143]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #143"
```

### S3-T02 (#144)

Người thực thi: Đức Quang · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t02-cai-dat-tim-theo
git status
git add .
git commit -m "S3-T02: Cài đặt tìm theo số căn hộ và theo tên chủ hộ, kèm thông báo khi không có kết quả [#144]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #144"
```

### S3-T03 (#145)

Người thực thi: Mạnh Trường · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t03-hien-thi-tong-so
git status
git add .
git commit -m "S3-T03: Hiển thị tổng số tiền còn nợ của hộ trong từng kết quả tìm kiếm [#145]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #145"
```

### S3-T04 (#146)

Người thực thi: Thanh Tuấn · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t04-viet-va-chay-test
git status
git add .
git commit -m "S3-T04: Viết và chạy test case cho AC-US27-01..04 [#146]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #146"
```

### S3-T05 (#147)

Người thực thi: Thành Nam · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t05-cai-dat-cac-truy
git status
git add .
git commit -m "S3-T05: Cài đặt các truy vấn trạng thái của từng khoản thu (đã đóng, đóng một phần, chưa đóng) và lịch sử thanh toán của một hộ [#147]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #147"
```

### S3-T06 (#148)

Người thực thi: Tiến Thành · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t06-xay-dung-man-hinh
git status
git add .
git commit -m "S3-T06: Xây dựng màn hình tổng quan khoản thu của hộ (khoản thu, số tiền phải đóng, đã đóng, còn lại, trạng thái) [#148]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #148"
```

### S3-T07 (#149)

Người thực thi: Mạnh Trường · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t07-xay-dung-danh-sach
git status
git add .
git commit -m "S3-T07: Xây dựng danh sách lịch sử thanh toán, đánh dấu các thanh toán đã hủy [#149]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #149"
```

### S3-T08 (#150)

Người thực thi: Châu Tuấn · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t08-viet-va-chay-test
git status
git add .
git commit -m "S3-T08: Viết và chạy test case cho AC-US29-01..03 [#150]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #150"
```

### S3-T09 (#151)

Người thực thi: Đức Quang · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t09-cai-dat-truy-van
git status
git add .
git commit -m "S3-T09: Cài đặt truy vấn các hộ còn số tiền lớn hơn 0 cho một khoản thu và kỳ được chọn, chỉ tính khoản thu bắt buộc [#151]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #151"
```

### S3-T10 (#152)

Người thực thi: Tiến Thành · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t10-xay-dung-danh-sach
git status
git add .
git commit -m "S3-T10: Xây dựng danh sách hộ chưa đóng với bộ lọc theo khoản thu và kỳ [#152]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #152"
```

### S3-T11 (#153)

Người thực thi: Thanh Tuấn · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t11-viet-va-chay-test
git status
git add .
git commit -m "S3-T11: Viết và chạy test case cho AC-US31-01..03 [#153]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #153"
```

### S3-T12 (#154)

Người thực thi: Thành Nam · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t12-cai-dat-viec-tinh
git status
git add .
git commit -m "S3-T12: Cài đặt việc tính tổng số tiền đã thu và còn lại theo khoản thu và theo tháng, không tính các thanh toán đã hủy [#154]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #154"
```

### S3-T13 (#155)

Người thực thi: Đức Quang · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t13-xay-dung-man-hinh
git status
git add .
git commit -m "S3-T13: Xây dựng màn hình thống kê thu phí (dạng bảng, không có biểu đồ) [#155]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #155"
```

### S3-T14 (#156)

Người thực thi: Mạnh Trường · Người review: Thanh Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t14-doi-chieu-tong-thong
git status
git add .
git commit -m "S3-T14: Đối chiếu tổng thống kê với danh sách thanh toán trên bộ dữ liệu trình diễn và ghi lại kết quả [#156]"
git push -u origin HEAD
gh pr create --base main --reviewer GreentunaNTT --fill --body "Closes #156"
```

### S3-T15 (#157)

Người thực thi: Châu Tuấn · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t15-viet-va-chay-test
git status
git add .
git commit -m "S3-T15: Viết và chạy test case cho AC-US32-01..03 [#157]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #157"
```

### S3-T16 (#158)

Người thực thi: Mạnh Trường · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t16-cai-dat-viec-tinh
git status
git add .
git commit -m "S3-T16: Cài đặt việc tính tổng số tiền và danh sách người đóng góp cho từng đợt tự nguyện [#158]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #158"
```

### S3-T17 (#159)

Người thực thi: Tiến Thành · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t17-xay-dung-man-hinh
git status
git add .
git commit -m "S3-T17: Xây dựng màn hình thống kê đợt đóng góp [#159]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #159"
```

### S3-T18 (#160)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t18-viet-va-chay-test
git status
git add .
git commit -m "S3-T18: Viết và chạy test case cho AC-US33-01..02 [#160]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #160"
```

### S3-T19 (#161)

Người thực thi: Thành Nam · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t19-cai-dat-tim-nhan
git status
git add .
git commit -m "S3-T19: Cài đặt tìm nhân khẩu theo họ tên và thông tin cơ bản, trả về hộ gia đình của từng kết quả [#161]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #161"
```

### S3-T20 (#162)

Người thực thi: Đức Quang · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t20-xay-dung-man-hinh
git status
git add .
git commit -m "S3-T20: Xây dựng màn hình tìm kiếm nhân khẩu [#162]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #162"
```

### S3-T21 (#163)

Người thực thi: Châu Tuấn · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t21-viet-va-chay-test
git status
git add .
git commit -m "S3-T21: Viết và chạy test case cho AC-US28-01..02 [#163]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #163"
```

### S3-T22 (#164)

Người thực thi: Đức Quang · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t22-cai-dat-viec-sao
git status
git add .
git commit -m "S3-T22: Cài đặt việc sao lưu toàn bộ dữ liệu hệ thống bằng một thao tác vào một file có dấu thời gian [#164]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #164"
```

### S3-T23 (#165)

Người thực thi: Mạnh Trường · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t23-cai-dat-viec-khoi
git status
git add .
git commit -m "S3-T23: Cài đặt việc khôi phục từ file sao lưu, có bước xác nhận rõ ràng và cảnh báo rằng dữ liệu hiện tại sẽ bị thay thế [#165]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #165"
```

### S3-T24 (#166)

Người thực thi: Tiến Thành · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t24-them-tuy-chon-sao
git status
git add .
git commit -m "S3-T24: Thêm tùy chọn sao lưu theo lịch (hằng ngày là mặc định đề xuất, chưa chốt) và giới hạn sao lưu, khôi phục cho quản trị viên [#166]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #166"
```

### S3-T25 (#167)

Người thực thi: Châu Tuấn · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t25-viet-va-chay-test
git status
git add .
git commit -m "S3-T25: Viết và chạy test case cho AC-US38-01..04, gồm cả việc khôi phục vào một cơ sở dữ liệu trống và so sánh số bản ghi và tổng số tiền đã thu [#167]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #167"
```

### S3-T26 (#168)

Người thực thi: Thành Nam · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t26-cai-dat-viec-che
git status
git add .
git commit -m "S3-T26: Cài đặt việc che số giấy tờ trong danh sách và kết quả tìm kiếm (hiển thị 4 ký tự cuối, đề xuất) [#168]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #168"
```

### S3-T27 (#169)

Người thực thi: Tiến Thành · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t27-cai-dat-quyen-chi
git status
git add .
git commit -m "S3-T27: Cài đặt quyền chỉ cho các vai trò được phép xem số giấy tờ đầy đủ [#169]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #169"
```

### S3-T28 (#170)

Người thực thi: Thanh Tuấn · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t28-viet-va-chay-test
git status
git add .
git commit -m "S3-T28: Viết và chạy test case cho AC-US35-01..03 [#170]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #170"
```

### S3-T29 (#171)

Người thực thi: Mạnh Trường · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t29-mo-rong-bo-du
git status
git add .
git commit -m "S3-T29: Mở rộng bộ dữ liệu trình diễn giả lên khoảng 500 hộ gia đình kèm nhân khẩu và thanh toán [#171]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #171"
```

### S3-T30 (#172)

Người thực thi: Đức Quang · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t30-them-chi-muc-co
git status
git add .
git commit -m "S3-T30: Thêm chỉ mục cơ sở dữ liệu cho các cột được tìm kiếm [#172]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #172"
```

### S3-T31 (#173)

Người thực thi: Châu Tuấn · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t31-do-thoi-gian-phan
git status
git add .
git commit -m "S3-T31: Đo thời gian phản hồi của các màn hình tìm kiếm và danh sách so với mục tiêu 3 giây và ghi lại kết quả [#173]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #173"
```

### S3-T32 (#174)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t32-ra-soat-moi-man
git status
git add .
git commit -m "S3-T32: Rà soát mọi màn hình về chữ tiếng Việt, định dạng VND và thông báo lỗi, và liệt kê các chỗ cần sửa [#174]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #174"
```

### S3-T33 (#175)

Người thực thi: Thành Nam · Người review: Tiến Thành

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t33-ap-dung-cac-cho
git status
git add .
git commit -m "S3-T33: Áp dụng các chỗ sửa đã liệt kê về chữ, định dạng và thông báo [#175]"
git push -u origin HEAD
gh pr create --base main --reviewer thenggne --fill --body "Closes #175"
```

### S3-T34 (#176)

Người thực thi: Châu Tuấn · Người review: Thanh Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t34-chay-thu-luong-chinh
git status
git add .
git commit -m "S3-T34: Chạy thử luồng chính cùng một người đóng vai không phải lập trình viên và ghi lại kết quả [#176]"
git push -u origin HEAD
gh pr create --base main --reviewer GreentunaNTT --fill --body "Closes #176"
```

### S3-T35 (#177)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t35-chay-kiem-thu-hoi
git status
git add .
git commit -m "S3-T35: Chạy kiểm thử hồi quy các Acceptance Criteria của Sprint 1 (tài khoản, hộ gia đình, nhân khẩu) trên cơ sở dữ liệu sạch và ghi lại lỗi [#177]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #177"
```

### S3-T36 (#178)

Người thực thi: Châu Tuấn · Người review: Mạnh Trường

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t36-chay-kiem-thu-hoi
git status
git add .
git commit -m "S3-T36: Chạy kiểm thử hồi quy các Acceptance Criteria của Sprint 2 (khoản thu, thanh toán, tài khoản) trên cơ sở dữ liệu sạch và ghi lại lỗi [#178]"
git push -u origin HEAD
gh pr create --base main --reviewer truonglm16375 --fill --body "Closes #178"
```

### S3-T37 (#179)

Người thực thi: Mạnh Trường · Người review: Thanh Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t37-chay-kiem-thu-hoi
git status
git add .
git commit -m "S3-T37: Chạy kiểm thử hồi quy các Acceptance Criteria của Sprint 3 (tìm kiếm, thống kê) trên cơ sở dữ liệu sạch và ghi lại lỗi [#179]"
git push -u origin HEAD
gh pr create --base main --reviewer GreentunaNTT --fill --body "Closes #179"
```

### S3-T38 (#180)

Người thực thi: Thành Nam · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t38-kiem-tra-quyen-cua
git status
git add .
git commit -m "S3-T38: Kiểm tra quyền của các vai trò trên mọi màn hình theo ma trận vai trò và khắc phục các chỗ thiếu [#180]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #180"
```

### S3-T39 (#181)

Người thực thi: Đức Quang · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t39-sua-cac-loi-tim
git status
git add .
git commit -m "S3-T39: Sửa các lỗi tìm thấy trong đợt hồi quy ở các module tài khoản, hộ gia đình và nhân khẩu [#181]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #181"
```

### S3-T40 (#182)

Người thực thi: Mạnh Trường · Người review: Thành Nam

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t40-sua-cac-loi-tim
git status
git add .
git commit -m "S3-T40: Sửa các lỗi tìm thấy trong đợt hồi quy ở các module khoản thu và thanh toán [#182]"
git push -u origin HEAD
gh pr create --base main --reviewer vothanhnamnn --fill --body "Closes #182"
```

### S3-T41 (#183)

Người thực thi: Tiến Thành · Người review: Đức Quang

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t41-sua-cac-loi-tim
git status
git add .
git commit -m "S3-T41: Sửa các lỗi tìm thấy ở các màn hình tìm kiếm và thống kê và trong buổi chạy thử tính dễ dùng [#183]"
git push -u origin HEAD
gh pr create --base main --reviewer BlueKevin66-code --fill --body "Closes #183"
```

### S3-T42 (#184)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t42-viet-huong-dan-su
git status
git add .
git commit -m "S3-T42: Viết hướng dẫn sử dụng cho luồng chính (đăng nhập, hộ gia đình, khoản thu, thanh toán, tìm kiếm, thống kê) [#184]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #184"
```

### S3-T43 (#185)

Người thực thi: Thành Nam · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t43-viet-huong-dan-cai
git status
git add .
git commit -m "S3-T43: Viết hướng dẫn cài đặt và chạy (thiết lập cơ sở dữ liệu, tài khoản nạp sẵn, bộ dữ liệu trình diễn, sao lưu và khôi phục) [#185]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #185"
```

### S3-T44 (#186)

Người thực thi: Châu Tuấn · Người review: Thanh Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t44-cap-nhat-readme-va
git status
git add .
git commit -m "S3-T44: Cập nhật README và các tài liệu dự án lên trạng thái v1.0 cuối cùng và liệt kê các story chưa xếp kế hoạch như các hạn chế đã biết [#186]"
git push -u origin HEAD
gh pr create --base main --reviewer GreentunaNTT --fill --body "Closes #186"
```

### S3-T45 (#187)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t45-ghi-lai-ket-qua
git status
git add .
git commit -m "S3-T45: Ghi lại kết quả kiểm thử cuối cùng của mọi Acceptance Criteria và danh sách các lỗi còn mở [#187]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #187"
```

### S3-T46 (#188)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t46-po-nghiem-thu-us
git status
git add .
git commit -m "S3-T46: PO nghiệm thu US-27, US-28, US-29 và US-31 theo Acceptance Criteria của từng story [#188]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #188"
```

### S3-T47 (#189)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t47-po-nghiem-thu-us
git status
git add .
git commit -m "S3-T47: PO nghiệm thu US-35 và US-38 theo Acceptance Criteria của từng story [#189]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #189"
```

### S3-T48 (#190)

Người thực thi: Thanh Tuấn · Người review: Châu Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b docs/s3-t48-po-nghiem-thu-us
git status
git add .
git commit -m "S3-T48: PO nghiệm thu US-32, US-33, US-39 và US-40 theo Acceptance Criteria của từng story [#190]"
git push -u origin HEAD
gh pr create --base main --reviewer Aliospbc2006 --fill --body "Closes #190"
```

### S3-T49 (#191)

Người thực thi: Châu Tuấn · Người review: Thanh Tuấn

```powershell
git checkout main
git pull origin main
git checkout -b feature/s3-t49-chuan-bi-kich-ban
git status
git add .
git commit -m "S3-T49: Chuẩn bị kịch bản demo cuối cùng và buổi Sprint 3 Review [#191]"
git push -u origin HEAD
gh pr create --base main --reviewer GreentunaNTT --fill --body "Closes #191"
```
