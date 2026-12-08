<!-- >>> [S3-T42] bắt đầu: hướng dẫn sử dụng BlueMoon v1.0 cho Quản trị hệ thống và Thủ quỹ, theo từng màn hình -->
# Hướng dẫn sử dụng BlueMoon v1.0 cho Quản trị hệ thống và Thủ quỹ – BẢN NHÁP

> **Đối tượng:** người dùng cuối là **Quản trị hệ thống** (Ban quản lý) và **Thủ quỹ**. Cài đặt, cấu hình, cờ dòng lệnh: xem `docs/Huong_Dan_Cai_Dat.md`.
>
> **Bản nháp, chờ người thật đọc và thử.** Tài liệu được soạn bằng cách đọc mã nguồn (tên nút, tên cột, thông báo trong ngoặc kép đều lấy đúng từ mã) và kết quả `./mvnw -o test`. **Giao diện Swing chưa từng được mở bằng mắt** trong quá trình soạn, nên chưa kiểm được bố cục, màu sắc, vị trí nút. Chỗ nào tài liệu lệch với màn hình thật, hãy ghi lại để sửa tài liệu. Các chữ **ĐỀ XUẤT** là quy tắc nhóm tạm chọn, đang chờ Product Owner xác nhận (xem `docs/Luu_Y_Cho_PO_S3.md`).

## 1. Hai vai trò và những gì mỗi vai trò làm được

Ứng dụng chỉ **hiện** các mục và nút mà vai trò của bạn được dùng; ngoài ra, mọi thao tác còn được kiểm tra quyền lần nữa ở tầng xử lý, nên không thể vượt quyền bằng cách nào khác trong ứng dụng.

| Việc | Quản trị hệ thống | Thủ quỹ |
|---|---|---|
| Xem, tìm hộ gia đình và nhân khẩu | Có | Có |
| Thêm, sửa hộ gia đình | Có | Không |
| Thêm, sửa nhân khẩu; ghi biến động; ghi tạm trú / tạm vắng | Có | Không (chỉ xem, kể cả xem lịch sử) |
| Xem khoản thu, khoản phải thu, thanh toán, hộ chưa đóng | Có | Có |
| Thêm, sửa, ngừng áp dụng, xóa khoản thu; đổi đơn giá | Có | Không |
| Sinh khoản phải thu | Có | Không (chỉ xem và xem cách tính) |
| Ghi nhận, sửa, hủy thanh toán; xem và in biên lai | Có | Có |
| Xem thống kê thu phí và đóng góp tự nguyện | Có | Có |
| Xem **đầy đủ** số CCCD/CMND | Có | **Không** (luôn thấy bản che) |
| Quản lý tài khoản (thêm, đổi vai trò, vô hiệu hóa, đặt lại mật khẩu) | Có | Không |
| Sao lưu, khôi phục dữ liệu | Có | Không |
| Đổi mật khẩu của chính mình | Có | Có |

Chi tiết 14 quyền ở `docs/Ma_Tran_Vai_Tro_S3.md`.

## 2. Mở ứng dụng và đăng nhập

1. Mở ứng dụng; màn hình **"BlueMoon - Đăng nhập"** hiện ra với hai ô **Tên đăng nhập** và **Mật khẩu** và nút **Đăng nhập** (nhấn Enter cũng được).
2. Đăng nhập đúng: cửa sổ **"BlueMoon - Quản lý chung cư"** mở ra. Cuối cửa sổ có dòng "Xin chào, <họ tên> (<vai trò>)".
3. Đăng nhập sai (kể cả tài khoản không tồn tại hay đã bị vô hiệu hóa): luôn chỉ một thông báo chung **"Tên đăng nhập hoặc mật khẩu không đúng."** Ứng dụng cố ý không nói là sai tên hay sai mật khẩu.
4. **Khóa tạm thời:** nhập sai mật khẩu **5 lần liên tiếp** (số lần và số phút theo cấu hình, mặc định 5 lần và 15 phút) thì tài khoản bị **khóa trong 15 phút**, trong thời gian đó dù gõ đúng cũng bị từ chối với thông báo **"Đăng nhập tạm thời bị khóa do nhập sai nhiều lần. Vui lòng thử lại sau."** Đăng nhập đúng trước khi bị khóa thì bộ đếm về 0. Quản trị khác có thể gỡ khóa bằng **Đặt lại mật khẩu**.
5. **Ứng dụng không bắt đổi mật khẩu ở lần đầu.** Hãy đổi ngay mật khẩu tạm bạn được cấp (mục 3).

### Bố cục cửa sổ chính

- Thanh menu có hai mục: **Hệ thống** và **Chức năng**.
- **Chức năng** liệt kê các màn hình bạn được xem, theo thứ tự: Hộ gia đình, Nhân khẩu, Khoản thu, Khoản phải thu, Thanh toán, Lịch sử thanh toán, Hộ chưa đóng, Tìm kiếm, Thống kê, Đóng góp tự nguyện, Tìm nhân khẩu. Mở ứng dụng thì màn hình đầu tiên là **Hộ gia đình**.
- Mỗi lần chuyển sang một màn hình, danh sách được **tải lại** từ cơ sở dữ liệu. Nút **Tải lại** ở mỗi màn hình làm việc đó khi bạn muốn.
- Chọn một dòng trong bảng rồi bấm nút thao tác. Chưa chọn dòng mà bấm thì ứng dụng nhắc, ví dụ **"Vui lòng chọn một hộ trong danh sách."**
- Số tiền hiển thị dạng **7.000 đ** (chấm ngăn nghìn); khi nhập, có thể gõ 7000 hoặc 7.000 hoặc 362.500. Ngày luôn nhập và hiển thị dạng **dd/MM/yyyy** (ví dụ 05/11/2026). Diện tích hiển thị với dấu phẩy thập phân (ví dụ 75,5) nhưng khi nhập hãy gõ dấu chấm (75.5).
- Các ô có dấu ***** là bắt buộc. Nhập sai thì lý do hiện **ngay cạnh ô sai** (lưu không thành công và không ghi gì).

## 3. Menu Hệ thống

| Mục | Ai thấy | Làm gì |
|---|---|---|
| **Đổi mật khẩu...** | Cả hai | Nhập mật khẩu hiện tại, mật khẩu mới, nhập lại mật khẩu mới. Mật khẩu mới ít nhất 8 ký tự (theo cấu hình), không chỉ gồm khoảng trắng, **khác** mật khẩu cũ, và hai lần nhập phải khớp. Thành công: "Đổi mật khẩu thành công." |
| **Quản lý tài khoản...** | Quản trị | Xem mục 13 |
| **Sao lưu dữ liệu...** | Quản trị | Xem mục 12 |
| **Khôi phục dữ liệu...** | Quản trị | Xem mục 12 |
| **Đăng xuất** | Cả hai | Về màn hình đăng nhập |
| **Thoát** | Cả hai | Đóng ứng dụng |

Lỗi hay gặp khi đổi mật khẩu: "Mật khẩu hiện tại không đúng.", "Mật khẩu xác nhận không khớp.", "Mật khẩu mới phải khác mật khẩu hiện tại.", "Mật khẩu phải có ít nhất 8 ký tự."

## 4. Màn hình Hộ gia đình

Danh sách các hộ với cột **Số căn hộ, Chủ hộ, Diện tích (m²), Liên hệ**.

- **Tìm:** gõ vào ô "Tìm theo số căn hộ / chủ hộ:" rồi bấm **Tìm** hoặc Enter. Để trống rồi tìm thì hiện tất cả. **Lưu ý quan trọng:** màn hình này chỉ **không phân biệt chữ hoa, chữ thường**; **gõ không dấu chưa chắc ra kết quả** ("nguyen" có thể không tìm ra "Nguyễn"). Muốn tìm không dấu hãy dùng màn hình **Tìm kiếm** (mục 11) hoặc **Tìm nhân khẩu** (mục 17). Trên cơ sở dữ liệu MySQL thật, hành vi này còn phụ thuộc bảng mã so sánh của MySQL và **chưa được kiểm chứng** (xem `docs/Ket_Qua_Kiem_Thu_Cuoi_S3.md`).
- **Chi tiết:** chọn một hộ, bấm **Chi tiết** để mở hộp thoại **"Chi tiết hộ gia đình"**: thông tin hộ (căn hộ, chủ hộ, diện tích, liên hệ) và bảng nhân khẩu của hộ. Hộ chưa có nhân khẩu hiện **"Chưa có nhân khẩu nào."** Bảng nhân khẩu trong hộp thoại có các nút theo quyền (xem mục 5).
- **Thêm hộ** và **Sửa** (chỉ **Quản trị** thấy): điền **Số căn hộ \***, **Tên chủ hộ \***, **Diện tích (m²) \***, **Liên hệ (điện thoại) \***.
  - Diện tích phải là số lớn hơn 0, tối đa 2 chữ số thập phân và không quá 10.000 m². Lỗi: "Diện tích phải lớn hơn 0.", "Diện tích phải là một số (ví dụ 75.5).", "Diện tích chỉ được có tối đa 2 chữ số thập phân.", "Diện tích không được vượt quá 10.000 m²."
  - Số căn hộ đã có: **"Căn hộ A-101 đã tồn tại. Hãy nhập số căn hộ khác."** (thay A-101 bằng số bạn nhập).
  - Ô bắt buộc để trống: "<tên ô> là bắt buộc." Ô quá dài: "<tên ô> không được dài quá N ký tự."

## 5. Màn hình Nhân khẩu (và bảng nhân khẩu trong chi tiết hộ)

Cột: **Căn hộ, Họ tên, Ngày sinh, Giới tính, Quan hệ với chủ hộ, Trạng thái, Tạm trú / tạm vắng**. Trong chi tiết hộ, cột Căn hộ được ẩn.

- **Tìm:** ô "Tìm theo họ tên / căn hộ:". Giống màn hình Hộ gia đình: chỉ không phân biệt hoa thường, **không đảm bảo bỏ dấu**. Dùng **Tìm nhân khẩu** để tìm không dấu.
- **Trạng thái cư trú** tính theo ngày hôm nay từ các biến động: **Chưa chuyển đến**, **Đang cư trú**, **Đã rời đi**. Cột tạm trú / tạm vắng hiện loại, khoảng ngày và trạng thái (**Chưa bắt đầu**, **Đang hiệu lực**, **Đã hết hạn**; dòng đã hết hạn được tô đỏ).
- **Xem lịch sử** (cả hai vai trò): hộp thoại **"Lịch sử: <họ tên>"** liệt kê các biến động và các lần tạm trú / tạm vắng ("(chưa có)" nếu chưa có).
- Các nút sau **chỉ Quản trị thấy**:
  - **Thêm nhân khẩu** (chỉ trong chi tiết hộ): Họ tên \*, Ngày sinh (dd/MM/yyyy) \*, Giới tính \*, Quan hệ với chủ hộ \*, Số CCCD/CMND (tùy chọn).
  - **Chuyển đến / sinh** (chỉ trong chi tiết hộ): thêm người mới kèm biến động đầu tiên; chọn Loại biến động (**Chuyển đến** hoặc **Sinh**), Ngày hiệu lực (mặc định hôm nay), Ghi chú.
  - **Sửa:** sửa hồ sơ nhân khẩu đang chọn.
  - **Ghi biến động:** Loại biến động (Chuyển đến, Sinh, Chuyển đi, Mất), Ngày hiệu lực \*, Ghi chú. Tiêu đề hộp thoại là "Ghi biến động: <họ tên>".
  - **Tạm trú / tạm vắng:** Loại \* (Tạm trú hoặc Tạm vắng), Từ ngày \*, Đến ngày \*, Lý do \*.
  - **Xem số giấy tờ:** xem mục 6.
- Quy tắc đáng chú ý (ứng dụng báo lỗi nếu vi phạm):
  - Số CCCD/CMND nếu nhập phải **gồm 9 hoặc 12 chữ số**: "Số CCCD/CMND phải gồm 9 hoặc 12 chữ số."
  - Ngày sinh không sau hôm nay: "Ngày sinh không được sau ngày hôm nay."
  - Ngày hiệu lực của biến động: "Ngày hiệu lực không được trước ngày sinh của nhân khẩu."; "Ngày hiệu lực không được trước biến động đầu tiên của nhân khẩu (...)"; ngày mất: "Ngày mất không được ở tương lai."
  - "Nhân khẩu đang cư trú nên không thể ghi "Chuyển đến"." (và tương tự theo trạng thái hiện tại); loại "Sinh" chỉ dùng khi thêm người mới bằng **Chuyển đến / sinh**.
  - Tạm trú / tạm vắng: "Ngày kết thúc không được trước ngày bắt đầu." và "Ngày bắt đầu không được trước ngày sinh của nhân khẩu."

## 6. Số CCCD/CMND bị che và cách Quản trị xem đầy đủ

- Ở **mọi danh sách** (Nhân khẩu, chi tiết hộ, Tìm nhân khẩu), số giấy tờ chỉ hiện **bản che**: mọi ký tự bị thay bằng dấu \* trừ **4 ký tự cuối** (ví dụ số 12 chữ số hiện 8 dấu \* rồi 4 chữ số cuối). Số có 4 ký tự trở xuống thì che hết.
- **Thủ quỹ không có cách nào xem số đầy đủ** trong ứng dụng; mục "Xem số giấy tờ" không hiện. Việc này được kiểm tra ở tầng xử lý chứ không chỉ ẩn nút.
- **Quản trị xem đầy đủ** bằng nút **Xem số giấy tờ** (chọn một nhân khẩu trước). Ứng dụng hỏi xác nhận **"Xem số giấy tờ đầy đủ"**: "Hiển thị số giấy tờ tùy thân đầy đủ của "<tên>"? Đây là dữ liệu cá nhân; hãy chắc chắn không có người không liên quan đứng gần màn hình." Bấm **Đồng ý** thì hiện "Số giấy tờ của "<tên>": <số>"; nhân khẩu chưa có số thì hiện "Nhân khẩu "<tên>" chưa có số giấy tờ."
- Quản trị cũng thấy số đầy đủ trong ô **Số CCCD/CMND** khi mở **Sửa** nhân khẩu và có thể sửa ở đó.
- Số giấy tờ **chưa có**: nhân khẩu vẫn lưu được (ô là tùy chọn).
- Lưu ý khác: **không tìm được nhân khẩu theo số giấy tờ** (cố ý, theo đề xuất bảo vệ dữ liệu cá nhân). Tệp sao lưu và việc che số xem mục 12.

## 7. Màn hình Khoản thu

Cột: **Tên khoản thu, Loại, Kỳ / đợt thu, Đơn giá / số tiền, Hạn nộp, Trạng thái**. Bộ lọc **Loại** (Tất cả, Bắt buộc, Tự nguyện) và **Trạng thái** (Tất cả, Đang áp dụng, Ngừng áp dụng). Khoản tự nguyện hiện "Không cố định" ở cột tiền.

Chỉ **Quản trị** thấy các nút sau:

- **Thêm khoản thu:** Tên khoản thu \*, Loại khoản thu \* (**Bắt buộc** hoặc **Tự nguyện**), Kỳ / đợt thu \* (ví dụ 11/2026), Cách tính \* (**Theo diện tích (đ/m²)** hoặc **Cố định mỗi hộ (đ/hộ)**), Đơn giá (đ) \* (ví dụ 7.000), Hạn nộp \* (dd/MM/yyyy).
  - Khoản **tự nguyện** không có cách tính và **không có đơn giá**: để trống đơn giá, nếu không báo "Khoản thu tự nguyện không có số tiền cố định, hãy để trống đơn giá."
  - Khoản **bắt buộc** thiếu cách tính hoặc đơn giá: "Cách tính là bắt buộc đối với khoản thu bắt buộc.", "Đơn giá là bắt buộc đối với khoản thu bắt buộc."
  - Trùng tên và kỳ: "Khoản thu "<tên>" của kỳ "<kỳ>" đã tồn tại. Hãy đổi tên khoản thu hoặc kỳ thu."
  - Mỗi **kỳ là một khoản thu riêng**: muốn thu tháng sau, tạo khoản thu mới cho kỳ mới.
- **Sửa:** chỉ sửa **Đơn giá** (của khoản bắt buộc) và **Hạn nộp**; tên, loại, kỳ, cách tính chỉ để xem. Khoản đã ngừng áp dụng thì: "Khoản thu đã ngừng áp dụng, hãy áp dụng lại trước khi sửa." Đổi đơn giá chỉ ảnh hưởng các khoản phải thu **sinh sau đó**; khoản phải thu đã sinh giữ đơn giá đã lưu (mục 8).
- **Ngừng áp dụng:** hỏi xác nhận; khoản không còn được đưa ra để chọn nhưng vẫn nằm trong lịch sử và báo cáo. **Áp dụng lại** đưa nó trở lại.
- **Xóa:** hỏi xác nhận; **chỉ xóa được khoản thu chưa dùng**. Đã có khoản phải thu hoặc thanh toán thì: "Khoản thu "<tên>" đã được sử dụng (đã có khoản phải thu hoặc thanh toán) nên không thể xóa. Hãy chuyển sang trạng thái ngừng áp dụng."

Thủ quỹ chỉ xem (nút Tải lại).

## 8. Sinh khoản phải thu và màn hình Khoản phải thu

Khoản phải thu là số tiền **mỗi hộ phải đóng** cho một khoản thu **bắt buộc** (khoản tự nguyện không có khoản phải thu).

**Quản trị sinh khoản phải thu:**

1. Mở **Chức năng > Khoản phải thu**, chọn **Khoản thu** ở ô phía trên, bấm **Sinh khoản phải thu...** (nút chỉ Quản trị thấy). Hộp thoại **"Sinh khoản phải thu"** hiện khoản thu, kỳ và hạn nộp, **đơn giá hiện hành** và **quy tắc làm tròn**.
2. Bấm **Sinh khoản phải thu**. Kết quả hiện trong khung bên dưới, ví dụ "Đã sinh N khoản phải thu cho "<tên>" kỳ <kỳ>."
3. Số tiền mỗi hộ = **diện tích hộ x đơn giá** (khoản "theo diện tích") hoặc **đơn giá** (khoản "cố định mỗi hộ"), làm tròn theo quy tắc **"làm tròn về đồng nguyên, từ 0,5 đồng trở lên thì lên"** (**ĐỀ XUẤT**, chờ PO). Diện tích và đơn giá được **chụp lại** lúc sinh: đổi đơn giá hay diện tích sau đó **không** làm đổi số tiền đã sinh.
4. **Sinh lại không làm trùng:** hộ đã có khoản phải thu của khoản thu và kỳ này được **giữ nguyên** ("Các khoản phải thu của "<tên>" kỳ <kỳ> đã tồn tại (N hộ), không tạo bản ghi nào mới."). Hộ mới thêm sau sẽ được sinh bổ sung ở lần bấm sau.
5. Hộ **chưa có diện tích hoặc diện tích bằng 0** bị **bỏ qua** và liệt kê kèm cảnh báo "CẢNH BÁO: bỏ qua N hộ có diện tích không hợp lệ hoặc không tính được số tiền, hãy sửa lại rồi sinh lại:". Sửa diện tích ở màn hình Hộ gia đình rồi sinh lại.
6. Chưa có khoản thu bắt buộc nào đang áp dụng: "Chưa có khoản thu bắt buộc nào đang áp dụng. Hãy tạo khoản thu ở màn hình Khoản thu trước."

**Màn hình Khoản phải thu** (cả hai vai trò): chọn **Khoản thu** để xem bảng **Căn hộ, Chủ hộ, Diện tích đã lưu, Đơn giá đã lưu, Cách làm tròn, Số tiền phải đóng, Đã nộp, Còn lại, Trạng thái** (**Chưa đóng**, **Đóng một phần**, **Đã đóng**).
- **Xem cách tính** (hoặc nhấp đúp vào dòng): hộp thoại **"Cách tính số tiền phải đóng"** giải thích công thức từ giá trị đã lưu, để Thủ quỹ giải thích với cư dân.

## 9. Ghi nhận thanh toán và màn hình Thanh toán

Màn hình **Thanh toán**: chọn **Khoản thu** ở phía trên. Bảng trên hiện từng hộ với **Căn hộ, Chủ hộ, Phải đóng, Đã nộp, Còn lại, Trạng thái**; bảng dưới là **Lịch sử thanh toán** của hộ đang chọn (hoặc của cả khoản thu nếu chưa chọn hộ) với cột **Ngày nộp, Căn hộ, Số tiền, Hình thức, Người thu, Tình trạng bản ghi**. Với khoản **tự nguyện**, cột trạng thái hiện **"Tự nguyện, không phải nợ"**.

**Ghi nhận một khoản thu bắt buộc (Quản trị và Thủ quỹ):**

1. Bấm **Ghi nhận thanh toán...**
2. Chọn **Hộ gia đình \*** rồi **Khoản thu \***. Danh sách khoản thu của hộ chỉ gồm khoản bắt buộc đang áp dụng **còn phải đóng** (kèm số còn lại) và khoản tự nguyện đang áp dụng. Hộ hết khoản phải đóng: "Hộ này không còn khoản thu nào phải đóng."
3. Dòng **Tình trạng** cho biết phải đóng, đã nộp, còn lại. Ô **Số tiền (đ)** được điền sẵn bằng số còn lại (có thể sửa; ví dụ 362.500).
4. Nhập **Ngày nộp \*** (mặc định hôm nay), chọn **Hình thức \*** (**Tiền mặt**, **Chuyển khoản**, **Khác**), bấm **Lưu thanh toán**.
5. Ứng dụng báo "Đã ghi nhận <số tiền> của hộ <căn hộ> cho "<khoản thu>" kỳ <kỳ>. Phải đóng ..., đã nộp ..., còn lại .... Trạng thái: ...".

**Trạng thái đóng phí** tính từ các thanh toán **còn hiệu lực**: **Chưa đóng** (chưa nộp gì), **Đóng một phần** (nộp một phần), **Đã đóng** (nộp đủ). Một hộ được đóng nhiều lần cho cùng một khoản.

**Quy tắc ghi nhận (lỗi hiện cạnh ô):**
- Số tiền phải là **số đồng nguyên dương**: "Số tiền phải là số đồng nguyên (không có phần lẻ dưới 1 đồng)."
- **Không nộp vượt** số còn lại: "Số tiền ... lớn hơn số tiền còn lại ... Hãy nhập tối đa ...". Khoản đã đóng đủ: "... đã đóng đủ ..., không nhận thêm thanh toán."
- **Ngày nộp không ở tương lai:** "Ngày nộp không được ở tương lai."
- Hộ chưa có khoản phải thu của khoản này: "Hộ <căn hộ> chưa có khoản phải thu cho khoản thu "<tên>" kỳ <kỳ>. Hãy sinh khoản phải thu trước khi ghi nhận thanh toán." (nhờ Quản trị sinh khoản phải thu, mục 8).
- Không chọn hộ, khoản thu hoặc hình thức: "Chưa chọn hộ gia đình.", "Chưa chọn khoản thu.", "Hình thức thanh toán là bắt buộc."
- Hai người ghi nhận cùng lúc cho một hộ và khoản thu thì ứng dụng xử lý lần lượt: người sau thấy số đã nộp mới nên không thể cùng vượt số phải đóng (đã kiểm thử trong cùng một máy; **chưa kiểm thử nhiều máy thật**).

## 10. Lịch sử thanh toán, sửa, hủy, biên lai

Màn hình **Lịch sử thanh toán** có bộ lọc **Khoản thu** (hoặc "Tất cả khoản thu") và **Căn hộ**, nút **Tìm**. Cột: **Mã, Ngày nộp, Căn hộ, Khoản thu, Kỳ, Số tiền, Hình thức, Người thu, Tình trạng, Ghi chú sửa / hủy**. Tình trạng bản ghi là **Còn hiệu lực** hoặc **Đã hủy**.

Cả Quản trị và Thủ quỹ (quyền ghi nhận thanh toán) thấy các nút:
- **Sửa...:** hộp thoại **"Sửa thanh toán"**: nhập **Số tiền mới (đ) \***, **Ngày nộp \***, **Hình thức \*** và **Lý do sửa \*** (bắt buộc), bấm **Lưu thay đổi**. Không đổi gì thì báo "Không có giá trị nào thay đổi (số tiền, ngày nộp, hình thức đều như cũ)." Không sửa được thanh toán đã hủy. Sau khi sửa, ứng dụng **tính lại** trạng thái đóng phí và cho biết (ví dụ "Trạng thái đóng phí được tính lại: Đã đóng -> Đóng một phần ...").
- **Hủy thanh toán...:** hộp thoại **"Hủy thanh toán"**: nhập **Lý do hủy \*** (bắt buộc), bấm **Hủy thanh toán**. Thanh toán **được giữ lại** và đánh dấu **Đã hủy**, không còn tính vào số đã nộp; **không có thao tác hoàn tác hủy** (ghi nhận thanh toán mới nếu cần).
- **Biên lai...:** mở biên lai (số dạng **BL-000123**) gồm căn hộ, khoản thu, kỳ, số tiền, ngày nộp, hình thức, người thu, cơ sở tính. Bấm **In...** để in; không in được thì hiện "Không in được biên lai. Hãy kiểm tra máy in đã bật và đã chọn đúng, rồi thử lại." Biên lai của thanh toán đã hủy ghi rõ **"ĐÃ HỦY"** và "biên lai này không còn giá trị".
- **Lịch sử thay đổi...:** liệt kê từng lần sửa, hủy kèm người làm, thời điểm và lý do.

Nếu người khác vừa sửa hoặc hủy thanh toán đó thì ứng dụng từ chối thao tác của bạn: "Thanh toán ... vừa được người khác sửa hoặc hủy nên thao tác của bạn không được thực hiện. Hãy mở lại Lịch sử thanh toán để xem trạng thái mới."

Khi **sửa hoặc hủy** làm đổi số đã nộp, ứng dụng **tính lại từ các thanh toán còn hiệu lực** (quy tắc **ĐỀ XUẤT**, chờ PO xác nhận cách xử lý khoản đã đóng đủ rồi bị sửa hoặc hủy).

## 11. Màn hình Tìm kiếm (hộ gia đình), kèm khoản thu và thanh toán

Dùng để tìm hộ **không phân biệt hoa thường và dấu** và thấy ngay số tiền còn nợ.

- Cột: **Số căn hộ, Chủ hộ, Diện tích (m²), Liên hệ, Tổng còn nợ**. "Tổng còn nợ" cộng số còn lại của các khoản **bắt buộc** (khoản tự nguyện không phải nợ).
- Ô "Tìm theo số căn hộ / tên chủ hộ:" + **Tìm** (hoặc Enter). Từ khóa là một phần của số căn hộ hoặc tên chủ hộ; **bỏ dấu cũng được** ("nguyen" ra "Nguyễn", "dang" ra "Đặng") và số căn hộ khớp cả khi bỏ dấu gạch hoặc khoảng trắng ("a101" ra "A-101"). Các ký tự % và _ chỉ là chữ thường.
- **Xem tất cả hộ:** quay về danh sách đầy đủ theo thứ tự số căn hộ tự nhiên (2A trước 10A). Để trống ô tìm rồi bấm Tìm cũng ra danh sách đầy đủ.
- Không có kết quả: **"Không tìm thấy hộ gia đình nào phù hợp với "<từ khóa>". Hãy kiểm tra lại số căn hộ hoặc tên chủ hộ, hoặc bấm "Xem tất cả hộ"."** Chưa có hộ nào: "Chưa có hộ gia đình nào."
- **Chi tiết:** mở "Chi tiết hộ gia đình" như mục 4.
- **Khoản thu và thanh toán** (hiện với người xem được khoản thu, tức cả hai vai trò): mở hộp thoại **"Khoản thu và thanh toán của hộ"** có hai thẻ:
  - **Khoản thu:** cột **Khoản thu, Kỳ, Phải đóng, Đã nộp, Còn lại, Trạng thái, Ghi chú**; dưới bảng là tổng "Các khoản bắt buộc: phải đóng ..., đã nộp ..., còn lại ... Đã đóng góp tự nguyện: ...". Hộ chưa có khoản thu: "Hộ <căn hộ> chưa có khoản thu nào."
  - **Lịch sử thanh toán:** cột **Ngày nộp, Khoản thu, Kỳ, Số tiền, Hình thức, Người thu, Tình trạng, Ghi chú**; thanh toán đã hủy được ghi chú và **không tính là đã đóng**. Hộ chưa có: "Hộ này chưa có thanh toán nào."

## 12. Sao lưu và khôi phục dữ liệu (chỉ Quản trị)

(Cấu hình thư mục, lịch tự động và quyền tệp: xem `docs/Huong_Dan_Cai_Dat.md`, mục 7.)

**Sao lưu bằng tay:**
1. **Hệ thống > Sao lưu dữ liệu...** Hộp **"Chọn thư mục lưu tệp sao lưu"** hiện ra (mở sẵn ở thư mục sao lưu cấu hình nếu có).
2. Chọn thư mục, bấm **"Sao lưu vào thư mục này"**.
3. Một lần bấm tạo **một tệp** `bluemoon_backup_<ngày giờ>.bmbak`. Hộp thoại báo đường dẫn tệp, số bản ghi từng bảng và tổng số tiền đã thu, kèm nhắc: **"Tệp chứa mã băm mật khẩu và dữ liệu cá nhân: hãy cất ở nơi an toàn."**

**Sao lưu tự động:** nếu lịch là hằng ngày (mặc định), ứng dụng tự tạo một bản mỗi ngày **khi đang chạy**. Nếu bản gần nhất cũ hơn một ngày hoặc lần tự động gần nhất bị lỗi, **thanh trạng thái** ở cuối cửa sổ có thêm chữ **đỏ** "Cảnh báo: sao lưu tự động chưa ổn (rê chuột vào đây để xem)" và một hộp thoại **"Cảnh báo sao lưu"** hiện khi bạn đăng nhập. Rê chuột vào chữ đỏ để xem nguyên nhân. Chỉ Quản trị thấy cảnh báo này. Xử lý: kiểm tra thư mục sao lưu (còn tồn tại, còn dung lượng, có quyền ghi) và sao lưu bằng tay.

**Khôi phục (xem kỹ trước khi bấm, không hoàn tác được):**
1. Đóng ứng dụng ở các máy khác; **sao lưu một bản mới** ngay trước khi khôi phục.
2. **Hệ thống > Khôi phục dữ liệu...** rồi chọn tệp `.bmbak` (hộp chọn lọc sẵn "Tệp sao lưu BlueMoon") bằng nút **Chọn tệp**.
3. Hộp thoại **xem trước** (nằm trong cửa sổ "Xác nhận khôi phục dữ liệu") hiện: đường dẫn tệp, thời điểm sao lưu, số bản ghi từng bảng, tổng số tiền đã thu và **danh sách tài khoản có trong tệp** (tên đăng nhập, vai trò, đang hoạt động hay đã vô hiệu hóa; tối đa 15 dòng). Hãy **đọc danh sách tài khoản**: sau khi khôi phục, chính các tài khoản này là tài khoản đăng nhập được.
4. Cảnh báo: **"toàn bộ dữ liệu hiện tại của hệ thống sẽ bị thay thế... Mọi thay đổi được thực hiện SAU thời điểm sao lưu sẽ bị mất và không hoàn tác được. Sau khi khôi phục, bạn sẽ phải đăng nhập lại..."** cùng lời nhắc chỉ khôi phục tệp do chính bạn sao lưu hoặc từ nguồn tin cậy. Nút **mặc định là "Hủy"**; chọn **Khôi phục** để tiếp tục.
5. Thành công: "Đã khôi phục dữ liệu thành công. Phiên đăng nhập đã kết thúc; hãy đăng nhập lại bằng tài khoản có trong bản sao lưu." Mật khẩu theo bản sao lưu, không phải mật khẩu hiện tại.
6. Khôi phục thay thế **toàn bộ** dữ liệu và là **một giao dịch**: lỗi giữa chừng thì dữ liệu hiện tại **giữ nguyên** ("Khôi phục không thành công; dữ liệu hiện tại được giữ nguyên. ..."). Không có khôi phục từng phần.
7. Ứng dụng từ chối tệp không phải của BlueMoon, tệp hỏng hoặc bị cắt cụt, tệp có cấu trúc bảng khác, tệp **không có tài khoản Quản trị nào đang hoạt động**, tệp lớn hơn 256 MB ("Tệp sao lưu quá lớn (tối đa 256 MB)."), hoặc tệp đã bị đổi sau lúc xem trước ("Tệp sao lưu đã thay đổi kể từ lúc xem trước. Hãy chọn tệp và xem trước lại trước khi khôi phục.").

**Hai điều cần biết:** (1) tệp sao lưu **không được mã hóa** và chứa **số giấy tờ đầy đủ** cùng **mã băm mật khẩu**: giữ tệp ở nơi an toàn, không gửi qua kênh chung. Mã băm SHA-256 trong tệp chỉ phát hiện tệp hỏng, **không chống được người cố ý sửa tệp** (chưa có HMAC, chờ PO). (2) Ứng dụng **không tự xóa bản sao lưu cũ**.

## 13. Quản lý tài khoản (chỉ Quản trị)

**Hệ thống > Quản lý tài khoản...** mở hộp thoại **"Quản lý tài khoản"** với cột **Tên đăng nhập, Họ tên, Vai trò, Trạng thái** (**Đang hoạt động** hoặc **Đã vô hiệu hóa**) và các nút:

- **Thêm tài khoản:** Tên đăng nhập \* (3 đến 50 ký tự: chữ thường không dấu, số, dấu chấm, gạch dưới hoặc gạch ngang), Họ tên \*, Vai trò \* (**Quản trị hệ thống** hoặc **Thủ quỹ**), Mật khẩu \* (ít nhất 8 ký tự). Trùng tên: "Tên đăng nhập <tên> đã tồn tại. Hãy chọn tên đăng nhập khác."
- **Đổi vai trò:** có hiệu lực ở **lần đăng nhập sau** của tài khoản đó. Phải còn ít nhất một Quản trị: "Phải còn ít nhất một tài khoản Quản trị hệ thống."
- **Vô hiệu hóa** (hỏi xác nhận): người đó không đăng nhập được nữa; tài khoản và lịch sử vẫn giữ. Không vô hiệu hóa được Quản trị đang hoạt động cuối cùng. **Kích hoạt lại** để dùng tiếp.
- **Đặt lại mật khẩu...:** nhập **Mật khẩu tạm thời mới \*** và **Nhập lại mật khẩu \***; báo mật khẩu tạm cho người dùng qua kênh an toàn và nhắc họ đổi ở **Hệ thống > Đổi mật khẩu**. Đặt lại cũng **gỡ khóa** tài khoản đang bị khóa vì nhập sai.

## 14. Màn hình Hộ chưa đóng

Cho biết hộ nào **còn nợ** một khoản thu bắt buộc.

1. Mở **Chức năng > Hộ chưa đóng**, chọn **Khoản thu** (tên) rồi **Kỳ** (mỗi kỳ liệt kê riêng, kỳ nhập sau ở trên).
2. Bảng hiện các hộ **chưa đóng đủ** với cột **Căn hộ, Chủ hộ, Phải đóng, Đã nộp, Còn lại, Trạng thái**; **Đóng một phần** tô màu cam, **Chưa đóng** tô màu đỏ. Dưới bảng là tổng: "<khoản thu> - kỳ <kỳ>: N hộ chưa đóng đủ, tổng còn lại ...".
3. Thông báo khi bảng trống: "Mọi hộ đã đóng đủ khoản thu "<tên>" kỳ <kỳ>." ; "Chưa có khoản phải thu nào cho khoản thu "<tên>" kỳ <kỳ>. Hãy sinh khoản phải thu ở màn hình Khoản phải thu trước." ; với khoản tự nguyện: "... là khoản tự nguyện nên không có hộ nào được tính là chưa đóng." ; chưa có khoản thu nào: "Chưa có khoản thu nào. Hãy tạo khoản thu ở màn hình Khoản thu."

## 15. Màn hình Thống kê (thu phí)

Quản trị và Thủ quỹ xem được. Hai thẻ:
- **Theo khoản thu và kỳ:** cột **Khoản thu, Kỳ, Loại, Phải thu, Đã thu, Còn lại, Số hộ, Đã đóng, Đóng một phần, Chưa đóng**. Với khoản tự nguyện, phải thu, còn lại và các cột trạng thái là không áp dụng, còn "Số hộ" hiện số hộ đóng góp.
- **Theo tháng:** cột **Tháng (kỳ), Số khoản thu, Phải thu, Đã thu, Còn lại, Số khoản phải thu, Đã đóng, Đóng một phần, Chưa đóng**.

Dòng tổng cộng bên dưới ghi phải thu, đã thu (trong đó **đóng góp tự nguyện**), còn lại và số khoản phải thu theo từng trạng thái. Chưa có khoản thu: "Chưa có khoản thu nào, mọi số liệu là 0 đ." Số liệu tính từ các thanh toán **còn hiệu lực**; thanh toán đã hủy không được tính.

## 16. Màn hình Đóng góp tự nguyện

Chọn **Đợt đóng góp** (một khoản thu loại Tự nguyện). Bảng **Căn hộ, Chủ hộ, Số tiền đóng góp, Số lần, Ngày đóng góp** (ngày gần nhất, kèm lần đầu); dưới bảng: "Tổng số tiền đã đóng góp: ... từ N hộ." Có ghi chú **"Hộ không có trong danh sách là hộ chưa đóng góp; đóng góp tự nguyện không phải là khoản nợ."** Chưa có đợt: "Chưa có đợt đóng góp tự nguyện nào. Hãy tạo khoản thu loại tự nguyện ở màn hình Khoản thu."

Để ghi một khoản đóng góp: Quản trị tạo khoản thu loại **Tự nguyện** (mục 7); rồi ở **Thanh toán** (mục 9) chọn hộ và khoản thu đó, nhập số tiền **bất kỳ lớn hơn 0**. Không có số phải đóng nên không bao giờ "nộp vượt", và một hộ đóng góp nhiều lần được.

## 17. Màn hình Tìm nhân khẩu

- Ô "Tìm theo họ tên:" + **Tìm** (hoặc Enter) và **Xem tất cả nhân khẩu**. Mặc dù nhãn ghi "họ tên", ô còn khớp theo **ngày sinh** (gõ dạng dd/MM/yyyy) và **số căn hộ** của hộ chứa người đó (số căn hộ khớp cả khi bỏ dấu gạch hoặc khoảng trắng). **Không tìm theo số giấy tờ.** Không phân biệt hoa thường và dấu.
- Kết quả gồm cả người **đã rời đi** (vì vẫn nằm trong lịch sử), sắp theo họ tên không dấu, cùng tên thì theo số căn hộ.
- Cột: **Họ tên, Ngày sinh, Giới tính, Quan hệ với chủ hộ, Trạng thái, Số giấy tờ** (bản che, mục 6), **Căn hộ, Chủ hộ**. Nút **Chi tiết hộ** mở hộp thoại chi tiết của hộ người đó.
- Không có kết quả: **"Không tìm thấy nhân khẩu nào phù hợp với "<từ khóa>". Hãy kiểm tra lại họ tên (có thể gõ không dấu), hoặc bấm "Xem tất cả nhân khẩu"."** Chưa có nhân khẩu: "Chưa có nhân khẩu nào."

## 18. Tra cứu nhanh theo việc

| Tôi muốn... | Vào đâu |
|---|---|
| Biết hộ nào còn nợ một khoản | Hộ chưa đóng (mục 14) |
| Biết một hộ nợ gì, đã đóng gì | Tìm kiếm, chọn hộ, "Khoản thu và thanh toán" (mục 11) |
| Thu tiền của một hộ | Thanh toán, "Ghi nhận thanh toán..." (mục 9) |
| Sửa tiền đã ghi nhầm | Lịch sử thanh toán, "Sửa..." (mục 10) |
| In biên lai | Lịch sử thanh toán, "Biên lai...", "In..." (mục 10) |
| Giải thích số tiền cho cư dân | Khoản phải thu, "Xem cách tính" (mục 8) |
| Báo cáo tổng thu | Thống kê (mục 15), Đóng góp tự nguyện (mục 16) |
| Tìm một người không nhớ dấu | Tìm nhân khẩu (mục 17) |
| Đổi mật khẩu của tôi | Hệ thống > Đổi mật khẩu... |

## 19. Lỗi thường gặp và cách xử lý (lời của chính ứng dụng)

| Bạn thấy | Nghĩa là | Cách xử lý |
|---|---|---|
| "Tên đăng nhập hoặc mật khẩu không đúng." | Sai tên hoặc mật khẩu, hoặc tài khoản đã bị vô hiệu hóa (ứng dụng không nói rõ) | Gõ lại cẩn thận; nếu vẫn sai, nhờ Quản trị kiểm tra trạng thái tài khoản |
| "Đăng nhập tạm thời bị khóa do nhập sai nhiều lần. Vui lòng thử lại sau." | Sai liên tiếp 5 lần, bị khóa 15 phút | Chờ đủ thời gian, hoặc nhờ Quản trị khác đặt lại mật khẩu |
| "Bạn không có quyền thực hiện chức năng này." | Vai trò của bạn không được làm việc này | Nhờ Quản trị làm, hoặc xin đổi vai trò |
| "Vui lòng đăng nhập để tiếp tục." | Phiên đăng nhập không còn | Ứng dụng đưa về màn hình đăng nhập; đăng nhập lại |
| "Không truy cập được cơ sở dữ liệu. Hãy kiểm tra MySQL đã chạy và cấu hình kết nối." | Mất kết nối cơ sở dữ liệu | Báo người cài đặt kiểm tra MySQL; thao tác đó chưa được ghi, hãy làm lại sau |
| "Đã xảy ra lỗi không mong muốn. Vui lòng thử lại hoặc liên hệ quản trị viên." | Lỗi không lường trước | Thử lại; nếu lặp lại, báo quản trị viên kèm các bước đã làm |
| "Vui lòng chọn một ... trong danh sách." | Bấm nút khi chưa chọn dòng | Chọn một dòng rồi bấm lại |
| "<Tên ô> là bắt buộc." / "... không hợp lệ, hãy nhập theo dạng dd/MM/yyyy." | Ô để trống hoặc ngày sai dạng | Điền ô cạnh dòng báo lỗi; ngày nhập như 05/11/2026 |
| "Số tiền ... lớn hơn số tiền còn lại ..." | Nộp nhiều hơn số còn phải đóng | Nhập số không vượt số gợi ý |
| "Hộ ... chưa có khoản phải thu cho khoản thu ..." | Chưa sinh khoản phải thu cho hộ đó | Nhờ Quản trị sinh khoản phải thu (mục 8) |
| "Căn hộ ... đã tồn tại." / "Khoản thu ... đã tồn tại." | Trùng dữ liệu đã có | Đổi số căn hộ, tên hoặc kỳ |
| "Khoản thu ... đã được sử dụng ... nên không thể xóa." | Khoản thu đã phát sinh khoản phải thu hoặc thanh toán | Dùng **Ngừng áp dụng** |
| "Không in được biên lai. ..." | Máy in chưa bật hoặc chọn sai | Kiểm tra máy in, thử lại |
| Chữ đỏ "Cảnh báo: sao lưu tự động chưa ổn..." | Bản sao lưu tự động cũ hoặc lỗi | Rê chuột để đọc nguyên nhân, sao lưu bằng tay, báo người cài đặt |

## 20. Điều tài liệu này chưa kiểm chứng

- Giao diện Swing **chưa được mở bằng mắt**: chưa kiểm bố cục, màu, hộp chọn tệp, in biên lai trên máy in thật, cảnh báo trên thanh trạng thái.
- Chưa có người dùng thật (Quản trị, Thủ quỹ) thử theo tài liệu; các tiêu chí cần con người đọc, như AC-US40-04, chưa kiểm.
- Chưa chạy trên MySQL 8 thật; chưa thử nhiều máy cùng lúc.
<!-- <<< [S3-T42] kết thúc -->
