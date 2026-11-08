# Bản ghi kết quả kiểm thử tự động – Sprint 1

> **Sinh tự động** từ kết quả Maven Surefire (`Backend/target/surefire-reports`), không gõ tay.

| Mục | Giá trị |
|---|---|
| Thời điểm chạy |  |
| Lệnh | `./mvnw test` |
| Môi trường | **H2 chế độ MySQL (bộ nhớ), KHÔNG phải MySQL thật** – script trong `Database/*.sql` được chạy nguyên bản nhưng chưa kiểm tra trên MySQL 8 |
| Tổng số test | 86 |
| Đạt / Lỗi / Bỏ qua | 86 / 0 / 0 |

## Phạm vi và giới hạn

- Đây là kiểm thử **tự động ở tầng service/DAO**. Giao diện Swing mới được biên dịch, **chưa được chạy thử bằng tay** (S1-T50 cần người thật).
- Kết quả này **không thay thế** việc PO nghiệm thu (S1-T52 đến S1-T54) hay trạng thái "Done" trên bảng dự án.
- Tên test dạng `ac_usNN_MM_…` ứng với tiêu chí chấp nhận `AC-USNN-MM` trong `06_Product_Backlog_Sprint_Plan`.

## Kết quả theo task

### S1-T03 – 2/2 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `SchemaAndSeedTest.statement_splitter` | T03: bộ tách câu lệnh bỏ chú thích cả dòng và tách đúng theo dấu chấm phẩy |
| PASS | `SchemaAndSeedTest.schema_creation_is_idempotent` | T03: chạy script tạo bảng nhiều lần vẫn an toàn |

### S1-T07 – 2/2 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `PasswordHasherTest.corrupted_hash_is_rejected` | T07: bản băm hỏng không làm chương trình lỗi mà chỉ bị từ chối |
| PASS | `PasswordHasherTest.iterations_are_stored_with_hash` | T07: số vòng lặp được lưu và dùng lại khi xác minh |

### S1-T08 – 3/3 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `SchemaAndSeedTest.seeding_without_configured_password_fails_clearly` | T08: chưa có tài khoản và chưa cấu hình mật khẩu thì báo lỗi rõ ràng, không tạo tài khoản mặc định |
| PASS | `SchemaAndSeedTest.seeding_happens_once_and_enforces_min_length` | T08: tạo quản trị đúng một lần, lần sau không đụng tới; mật khẩu quá ngắn bị từ chối |
| PASS | `SchemaAndSeedTest.example_config_contains_no_secrets` | T08/T03: file cấu hình mẫu trong repo không chứa mật khẩu nào |

### S1-T10 – 1/1 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `AuthServiceTest.username_is_case_insensitive_and_trimmed` | T10: tên đăng nhập không phân biệt hoa thường và bỏ khoảng trắng hai đầu |

### S1-T11 – 5/5 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `AuthServiceTest.ac_us01_01_login_success_opens_session_with_role` | AC-US01-01: đăng nhập đúng mở phiên với vai trò của tài khoản |
| PASS | `AuthServiceTest.ac_us01_02_every_failure_gives_same_generic_message_and_no_session` | AC-US01-02: sai tên, sai mật khẩu, để trống đều cùng MỘT thông báo chung và không tạo phiên |
| PASS | `AuthServiceTest.ac_us01_02_message_leaks_nothing` | AC-US01-02: thông báo lỗi không chứa tên đăng nhập hay chi tiết nội bộ |
| PASS | `AuthServiceTest.ac_us01_03_management_functions_blocked_before_login` | AC-US01-03: chưa đăng nhập thì mọi chức năng quản lý bị chặn ở tầng service |
| PASS | `AuthServiceTest.ac_us01_03_logout_blocks_again` | AC-US01-03: sau khi đăng xuất, quay lại trạng thái bị chặn |

### S1-T13 – 1/1 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `AuthServiceTest.t13_unknown_usernames_never_reveal_existence` | T13: đăng nhập sai với tên không tồn tại không bị khóa và không khác biệt về thông báo |

### S1-T14 – 8/8 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `AuthServiceTest.ac_us02_01_passwords_stored_only_as_salted_hash` | AC-US02-01: mật khẩu chỉ lưu dạng băm có muối, không có chuỗi mật khẩu đọc được trong DB |
| PASS | `AuthServiceTest.ac_us02_02_lock_expires_after_configured_duration` | AC-US02-02: hết thời gian khóa thì đăng nhập lại được; thời gian khóa lấy từ cấu hình |
| PASS | `AuthServiceTest.ac_us02_02_lock_is_per_account` | AC-US02-02: khóa một tài khoản không ảnh hưởng tài khoản khác |
| PASS | `AuthServiceTest.ac_us02_02_locks_after_n_failures_even_with_correct_password` | AC-US02-02: sai liên tiếp N=5 lần thì khóa; đúng mật khẩu vẫn bị từ chối khi đang khóa |
| PASS | `AuthServiceTest.ac_us02_02_counter_restarts_after_lock_expiry` | AC-US02-02: sau khi hết khóa, bộ đếm bắt đầu lại từ 0 (không bị khóa lại ngay ở lần sai đầu) |
| PASS | `AuthServiceTest.ac_us02_03_success_resets_failure_counter` | AC-US02-03: đăng nhập đúng thì đặt lại bộ đếm sai liên tiếp |
| PASS | `PasswordHasherTest.ac_us02_01_hash_and_verify` | AC-US02-01: băm khác mật khẩu gốc và xác minh đúng/sai |
| PASS | `PasswordHasherTest.ac_us02_01_salt_is_random` | AC-US02-01: cùng mật khẩu nhưng muối khác nhau cho giá trị băm khác nhau |

### S1-T16 – 3/3 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `ChangePasswordTest.minimum_length_comes_from_config` | T16: độ dài tối thiểu lấy từ cấu hình |
| PASS | `ChangePasswordTest.new_password_must_differ_from_current` | T16: mật khẩu mới phải khác mật khẩu hiện tại |
| PASS | `ChangePasswordTest.multiple_field_errors_reported_together` | T16: nhiều lỗi cùng lúc được báo theo từng trường |

### S1-T17 – 4/4 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `ChangePasswordTest.ac_us03_01_change_succeeds` | AC-US03-01: đổi thành công, mật khẩu cũ hết hiệu lực, mật khẩu mới đăng nhập được |
| PASS | `ChangePasswordTest.ac_us03_02_wrong_current_password_rejected` | AC-US03-02: mật khẩu hiện tại sai bị từ chối và mật khẩu không đổi |
| PASS | `ChangePasswordTest.ac_us03_03_rule_violations_rejected` | AC-US03-03: mật khẩu mới ngắn hơn quy định, rỗng, chỉ khoảng trắng đều bị từ chối |
| PASS | `ChangePasswordTest.ac_us03_03_confirmation_mismatch_rejected` | AC-US03-03: xác nhận không khớp bị từ chối với thông báo rõ ràng |

### S1-T20 – 2/2 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `HouseholdAddTest.comma_decimal_is_accepted` | T20: chấp nhận dấu phẩy thập phân kiểu Việt Nam |
| PASS | `HouseholdAddTest.search_matches_apartment_or_owner_and_escapes_wildcards` | T20: tìm kiếm theo số căn hộ hoặc chủ hộ, ký tự % không khớp mọi thứ |

### S1-T21 – 4/4 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `HouseholdAddTest.ac_us06_01_valid_household_is_saved` | AC-US06-01: thêm hộ hợp lệ thì lưu và tìm thấy |
| PASS | `HouseholdAddTest.ac_us06_02_duplicate_apartment_rejected_naming_the_number` | AC-US06-02: trùng số căn hộ thì báo lỗi nêu rõ số căn hộ và không lưu thêm |
| PASS | `HouseholdAddTest.ac_us06_03_all_errors_reported_together` | AC-US06-03: nhiều trường sai cùng lúc được báo đồng thời |
| PASS | `HouseholdAddTest.ac_us06_03_invalid_input_saves_nothing_with_field_messages` | AC-US06-03: thiếu trường bắt buộc, diện tích rỗng/0/âm/không phải số thì không lưu và báo lỗi đúng trường |

### S1-T24 – 1/1 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `ResidentAddTest.adding_to_missing_household_is_not_found` | T24: thêm vào hộ không tồn tại báo NotFound |

### S1-T25 – 4/4 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `ResidentAddTest.ac_us10_01_id_number_formats` | AC-US10-01: số CCCD 12 chữ số và CMND 9 chữ số được chấp nhận |
| PASS | `ResidentAddTest.ac_us10_01_valid_resident_saved_without_id_number` | AC-US10-01: thêm nhân khẩu hợp lệ, số CCCD để trống vẫn lưu được |
| PASS | `ResidentAddTest.ac_us10_02_required_fields_enforced` | AC-US10-02: thiếu họ tên, ngày sinh, giới tính hoặc quan hệ thì không lưu và báo đúng trường |
| PASS | `ResidentAddTest.ac_us10_invalid_dates_and_id_rejected` | AC-US10: ngày sinh sai định dạng, không tồn tại hoặc ở tương lai bị từ chối; CCCD sai bị từ chối |

### S1-T26 – 2/2 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `SchemaAndSeedTest.demo_data_loads_once` | T26: nạp dữ liệu giả thành công; nạp lần hai bị từ chối để không nhân đôi |
| PASS | `SchemaAndSeedTest.demo_data_statuses_follow_dates` | T26: trạng thái trong dữ liệu giả đúng theo ngày (người chuyển đi, người sắp chuyển đi, tạm vắng hết hạn) |

### S1-T28 – 1/1 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `HouseholdDetailTest.detail_of_missing_household_is_not_found` | T28: hộ không tồn tại báo NotFound |

### S1-T29 – 2/2 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `HouseholdDetailTest.ac_us07_01_detail_shows_household_and_residents_with_status` | AC-US07-01: chi tiết hộ có thông tin hộ và danh sách nhân khẩu kèm trạng thái |
| PASS | `HouseholdDetailTest.ac_us07_02_household_without_residents_gives_empty_list` | AC-US07-02: hộ chưa có nhân khẩu trả về danh sách rỗng, không phải lỗi |

### S1-T31 – 1/1 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `HouseholdEditTest.editing_missing_household_is_not_found` | T31: sửa hộ không tồn tại báo NotFound |

### S1-T32 – 4/4 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `HouseholdEditTest.ac_us08_01_valid_edit_is_saved` | AC-US08-01: sửa hợp lệ thì lưu thay đổi |
| PASS | `HouseholdEditTest.ac_us08_02_changing_to_existing_apartment_rejected` | AC-US08-02: đổi sang số căn hộ đã có ở hộ khác bị từ chối, dữ liệu gốc giữ nguyên |
| PASS | `HouseholdEditTest.ac_us08_02_invalid_edit_keeps_original` | AC-US08-02: sửa không hợp lệ thì giữ nguyên dữ liệu gốc |
| PASS | `HouseholdEditTest.editing_keeps_own_apartment_number` | AC-US08: giữ nguyên số căn hộ của chính mình khi sửa không bị coi là trùng |

### S1-T34 – 1/1 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `ResidentEditTest.editing_missing_resident_is_not_found` | T34: sửa nhân khẩu không tồn tại báo NotFound |

### S1-T35 – 3/3 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `ResidentEditTest.ac_us11_01_valid_edit_saved` | AC-US11-01: sửa hợp lệ thì lưu thay đổi và vẫn thuộc hộ cũ |
| PASS | `ResidentEditTest.ac_us11_02_invalid_edit_keeps_original` | AC-US11-02: sửa không hợp lệ thì giữ nguyên dữ liệu gốc |
| PASS | `ResidentEditTest.ac_us11_03_there_is_no_delete_anywhere` | AC-US11-03: không có chức năng xóa nhân khẩu ở bất kỳ tầng nào (service, DAO) |

### S1-T37 – 1/1 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `MovementServiceTest.status_calculation_edge_cases` | T37: tính trạng thái thuần túy theo ngày (cùng ngày, trước biến động đầu) |

### S1-T39 – 7/7 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `MovementServiceTest.backdated_movement_that_breaks_sequence_is_rejected` | T39: ghi biến động chen vào quá khứ làm chuỗi sai thì bị từ chối |
| PASS | `MovementServiceTest.sequence_rules_are_enforced` | T39: không chuyển đi hai lần, không chuyển đến khi đang cư trú |
| PASS | `MovementServiceTest.arrival_before_first_departure_is_rejected` | T39: không ghi chuyển đến lùi về trước biến động đầu tiên của người đã cư trú sẵn |
| PASS | `MovementServiceTest.departure_before_first_arrival_is_rejected` | T39: không ghi chuyển đi lùi về trước ngày chuyển đến đầu tiên (không làm đảo trạng thái ban đầu) |
| PASS | `MovementServiceTest.birth_only_for_new_person_and_death_not_in_future` | T39: loại Sinh chỉ dùng khi thêm người mới; loại Mất không ghi cho ngày tương lai |
| PASS | `MovementServiceTest.effective_date_cannot_precede_birth` | T39: ngày hiệu lực không được trước ngày sinh |
| PASS | `MovementServiceTest.new_person_requires_joining_type_and_is_atomic` | T39: thêm người mới chỉ chấp nhận chuyển đến/sinh; lỗi thì không tạo nhân khẩu (giao dịch) |

### S1-T40 – 9/9 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `MovementServiceTest.ac_us12_01_arrival_adds_resident_residing_from_effective_date` | AC-US12-01: chuyển đến thêm nhân khẩu mới, đang cư trú từ ngày hiệu lực |
| PASS | `MovementServiceTest.ac_us12_01_birth_adds_resident` | AC-US12-01: sinh con thêm nhân khẩu mới |
| PASS | `MovementServiceTest.ac_us12_02_departure_marks_left_but_keeps_resident` | AC-US12-02: chuyển đi đánh dấu đã rời đi từ ngày hiệu lực, KHÔNG xóa, vẫn trong danh sách và lịch sử |
| PASS | `MovementServiceTest.ac_us12_02_death_is_final` | AC-US12-02: ghi mất đánh dấu rời đi và không cho thêm biến động sau đó |
| PASS | `MovementServiceTest.ac_us12_03_effective_date_required` | AC-US12-03: thiếu hoặc sai ngày hiệu lực bị từ chối |
| PASS | `MovementServiceTest.ac_us12_03_type_required` | AC-US12-03: thiếu loại biến động bị từ chối |
| PASS | `MovementServiceTest.returning_after_departure_is_allowed` | AC-US12: nhân khẩu đã chuyển đi có thể chuyển đến lại |
| PASS | `MovementServiceTest.t40_future_arrival_not_residing_until_effective_date` | T40: chuyển đến có ngày hiệu lực trong tương lai thì hôm nay chưa chuyển đến, đến ngày thì cư trú |
| PASS | `MovementServiceTest.t40_future_departure_does_not_change_today` | T40: chuyển đi ghi cho tháng sau thì hôm nay vẫn đang cư trú, qua ngày hiệu lực mới rời đi |

### S1-T43 – 2/2 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `TemporaryPeriodServiceTest.period_cannot_start_before_birth` | T43: ngày bắt đầu không được trước ngày sinh của nhân khẩu |
| PASS | `TemporaryPeriodServiceTest.missing_resident_is_not_found` | T43: nhân khẩu không tồn tại báo NotFound |

### S1-T44 – 5/5 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `TemporaryPeriodServiceTest.ac_us14_01_valid_period_saved` | AC-US14-01: ghi tạm trú / tạm vắng hợp lệ thì lưu |
| PASS | `TemporaryPeriodServiceTest.ac_us14_02_end_before_start_rejected` | AC-US14-02: ngày kết thúc trước ngày bắt đầu bị từ chối và không lưu |
| PASS | `TemporaryPeriodServiceTest.ac_us14_02_required_fields` | AC-US14-02: thiếu loại, ngày hoặc lý do bị từ chối theo từng trường |
| PASS | `TemporaryPeriodServiceTest.ac_us14_03_expired_periods_are_flagged` | AC-US14-03: đợt đã quá ngày kết thúc được đánh dấu Đã hết hạn; kết thúc hôm nay vẫn còn hiệu lực |
| PASS | `TemporaryPeriodServiceTest.ac_us14_03_expiry_visible_in_household_detail_and_changes_over_time` | AC-US14-03: đợt hết hạn hiện trong chi tiết hộ, và đổi tình trạng khi thời gian trôi qua |

### S1-T46 – 2/2 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `PermissionTest.last_admin_cannot_be_demoted` | T46: không cho hạ vai trò của Quản trị hệ thống cuối cùng |
| PASS | `PermissionTest.account_creation_validates_input` | T46: tạo tài khoản kiểm tra tên, họ tên, vai trò, mật khẩu và chặn trùng |

### S1-T48 – 1/1 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `ResidentListTest.list_all_filters_by_name_or_apartment` | T48: danh sách nhân khẩu toàn hệ thống lọc theo tên hoặc số căn hộ |

### S1-T49 – 5/5 đạt

| Kết quả | Test | Mô tả (DisplayName) |
|---|---|---|
| PASS | `PermissionTest.ac_us05_matrix_every_cell` | AC-US05: ma trận - Quản trị được tất cả; Thủ quỹ chỉ được xem hộ/nhân khẩu, tra khoản thu, ghi nhận phiếu thu |
| PASS | `PermissionTest.ac_us05_open_session_keeps_old_role` | AC-US05: phiên đang mở giữ nguyên vai trò cho đến khi đăng nhập lại |
| PASS | `PermissionTest.ac_us05_treasurer_forbidden_actions_are_blocked_in_services` | AC-US05: Thủ quỹ bị cấm thêm/sửa hộ, nhân khẩu, biến động, tạm trú/vắng, tài khoản |
| PASS | `PermissionTest.ac_us05_treasurer_allowed_actions_work` | AC-US05: Thủ quỹ vẫn tìm được hộ, xem chi tiết và danh sách nhân khẩu |
| PASS | `PermissionTest.ac_us05_role_change_takes_effect_on_next_login` | AC-US05: vai trò gán mới có hiệu lực ở lần đăng nhập sau |

