package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Gender;
import vn.bluemoon.model.Resident;
import vn.bluemoon.model.Role;

/**
 * [S3-T28] Test AC-US35-01..03: che số giấy tờ trong danh sách và tìm kiếm (logic ở [S3-T26]), quyền xem đầy đủ chỉ cho Quản trị, kiểm ở tầng service ([S3-T27]).
 * Chạy ở tầng service trên bộ dữ liệu trình diễn (xem {@link PaymentTestData}; 6 nhân khẩu có số giấy tờ). Giao diện Swing không được test tự động.
 */
class IdNumberMaskTest {

    // >>> [S3-T28] bắt đầu: test AC-US35-01..03 (hàm che, bản che ở mọi đường danh sách và tìm kiếm, quyền xem đầy đủ, xuất bị từ chối, không lộ số trong thông báo lỗi)
    private static final String HEAD_A101 = "001080000001";
    private static final String HEAD_A102 = "001175000002";

    @TempDir
    Path dir;

    private static String text(TestApp app, String sql) {
        return app.db.read(c -> {
            try (var st = c.createStatement(); var rs = st.executeQuery(sql)) {
                return rs.next() ? rs.getString(1) : null;
            }
        });
    }

    /** Mọi số giấy tờ đầy đủ đang lưu trong CSDL. */
    private static List<String> storedNumbers(TestApp app) {
        return app.db.read(c -> {
            List<String> numbers = new ArrayList<>();
            try (var st = c.createStatement(); var rs = st.executeQuery("SELECT id_number FROM residents WHERE id_number IS NOT NULL")) {
                while (rs.next()) {
                    numbers.add(rs.getString(1));
                }
            }
            return numbers;
        });
    }

    private static long residentId(TestApp app, String fullName) {
        return Long.parseLong(text(app, "SELECT id FROM residents WHERE full_name = '" + fullName + "'"));
    }

    private static long householdId(TestApp app, String apartment) {
        return Long.parseLong(text(app, "SELECT id FROM households WHERE apartment_number = '" + apartment + "'"));
    }

    /** Chữ của mọi đường DANH SÁCH và TÌM KIẾM nhân khẩu (toString của bản ghi gồm mọi trường): không được chứa số đầy đủ nào. */
    private static void assertNoFullNumberInAnyList(TestApp app, String who) {
        List<String> numbers = storedNumbers(app);
        assertFalse(numbers.isEmpty(), "Dữ liệu trình diễn phải có số giấy tờ");
        List<String> outputs = new ArrayList<>();
        outputs.add(app.ctx.residents.listAll("").toString());
        outputs.add(app.ctx.residents.listAll("Mẫu").toString());
        outputs.add(app.ctx.residentSearch.search("").toString());
        outputs.add(app.ctx.residentSearch.search("Nguyễn").toString());
        outputs.add(app.ctx.residentSearch.search("a-101").toString());
        for (String apartment : List.of("A-101", "A-102", "B-201", "B-202", "C-301")) {
            long id = householdId(app, apartment);
            outputs.add(app.ctx.residents.listByHousehold(id).toString());
            outputs.add(app.ctx.households.getDetail(id).toString());
        }
        for (String number : numbers) {
            for (String output : outputs) {
                assertFalse(output.contains(number), who + ": danh sách / tìm kiếm không được chứa số đầy đủ " + number);
            }
        }
    }

    @Test
    @DisplayName("AC-US35-01: hàm che chỉ giữ 4 ký tự cuối; số 4 ký tự trở xuống che hết; rỗng / null cho chuỗi rỗng; che rồi che lại không đổi")
    void ac_us35_01_mask_function_keeps_last_four_characters() {
        assertEquals("*****6789", IdNumberMask.mask("123456789"));
        assertEquals("********6789", IdNumberMask.mask("001080006789"));
        assertEquals("*2345", IdNumberMask.mask("12345"));
        assertEquals("****", IdNumberMask.mask("1234"), "Số đúng 4 ký tự mà hiện nguyên là lộ cả số");
        assertEquals("***", IdNumberMask.mask("123"));
        assertEquals("*", IdNumberMask.mask("1"));
        assertEquals("", IdNumberMask.mask(""));
        assertEquals("", IdNumberMask.mask("   "));
        assertEquals("", IdNumberMask.mask(null));
        assertEquals("*****6789", IdNumberMask.mask(IdNumberMask.mask("123456789")));
        assertEquals("*****6789", IdNumberMask.mask("  123456789  "), "Khoảng trắng hai đầu không được lọt vào bản che");

        Resident full = new Resident(7, 3, "Nguyễn Văn A", java.time.LocalDate.of(1990, 5, 15), Gender.MALE, "Chủ hộ", "123456789");
        Resident masked = IdNumberMask.maskedCopy(full);
        assertEquals("*****6789", masked.idNumber());
        assertEquals(new Resident(7, 3, "Nguyễn Văn A", java.time.LocalDate.of(1990, 5, 15), Gender.MALE, "Chủ hộ", "*****6789"), masked, "Các trường khác giữ nguyên");
        assertEquals("123456789", full.idNumber(), "Bản gốc không bị đổi");
        Resident none = new Resident(8, 3, "Không Số", java.time.LocalDate.of(2000, 1, 1), Gender.FEMALE, "Con", null);
        assertNull(IdNumberMask.maskedCopy(none).idNumber(), "Chưa có số vẫn là null");
    }

    @Test
    @DisplayName("AC-US35-01: kết quả tìm nhân khẩu chỉ có 4 ký tự cuối của số giấy tờ (Thủ quỹ), người không có số cho chuỗi rỗng")
    void ac_us35_01_search_results_show_last_four_only() {
        TestApp app = PaymentTestData.demo();
        List<ResidentSearchRow> rows = app.ctx.residentSearch.search("Nguyễn Văn Mẫu");
        assertEquals(1, rows.size());
        assertEquals("********0001", rows.get(0).idNumberText());
        assertTrue(rows.get(0).idNumberText().endsWith(HEAD_A101.substring(HEAD_A101.length() - 4)));

        List<ResidentSearchRow> everyone = app.ctx.residentSearch.search("");
        assertEquals(10, everyone.size());
        for (ResidentSearchRow row : everyone) {
            assertTrue(row.idNumberText().isEmpty() || row.idNumberText().matches("\\*{8}\\d{4}"), "Bản che hoặc rỗng: " + row.idNumberText());
        }
        assertEquals(1L, everyone.stream().filter(r -> r.fullName().equals("Lê Thị Mẫu")).filter(r -> r.idNumberText().isEmpty()).count(),
                "Người chưa có số giấy tờ: chuỗi rỗng");
        assertNoFullNumberInAnyList(app, "Thủ quỹ");
    }

    @Test
    @DisplayName("AC-US35-01: danh sách nhân khẩu, nhân khẩu của hộ và chi tiết hộ đều chỉ có bản che, kể cả với Quản trị; số trong CSDL không đổi")
    void ac_us35_01_every_list_path_is_masked_for_every_role() {
        TestApp app = PaymentTestData.demo();
        long a101 = householdId(app, "A-101");

        Resident listed = app.ctx.residents.listAll("Nguyễn Văn Mẫu").get(0).view().resident();
        assertEquals("********0001", listed.idNumber());
        assertEquals("********0001", app.ctx.residents.listByHousehold(a101).stream()
                .map(v -> v.resident()).filter(r -> r.fullName().equals("Nguyễn Văn Mẫu")).findFirst().orElseThrow().idNumber());
        assertEquals("********0001", app.ctx.households.getDetail(a101).residents().stream()
                .map(v -> v.resident()).filter(r -> r.fullName().equals("Nguyễn Văn Mẫu")).findFirst().orElseThrow().idNumber());
        assertNull(app.ctx.residents.listAll("Lê Thị Mẫu").get(0).view().resident().idNumber(), "Chưa có số: vẫn null, không thành chuỗi rỗng");
        assertNoFullNumberInAnyList(app, "Thủ quỹ");

        app.loginAdmin();
        assertEquals("********0001", app.ctx.residents.listAll("Nguyễn Văn Mẫu").get(0).view().resident().idNumber(),
                "AC-US35-01 áp dụng cho danh sách của mọi vai trò");
        assertEquals("********0001", app.ctx.residentSearch.search("Nguyễn Văn Mẫu").get(0).idNumberText());
        assertNoFullNumberInAnyList(app, "Quản trị");
        assertEquals(HEAD_A101, text(app, "SELECT id_number FROM residents WHERE full_name = 'Nguyễn Văn Mẫu'"), "Che chỉ khi hiển thị, không đổi dữ liệu lưu");
    }

    @Test
    @DisplayName("AC-US35-01: nhân khẩu mới thêm cũng chỉ hiện bản che trong danh sách và tìm kiếm; tìm theo số giấy tờ không ra kết quả")
    void ac_us35_01_new_resident_is_masked_and_id_number_is_not_searchable() {
        TestApp app = PaymentTestData.demo();
        app.loginAdmin();
        app.ctx.residents.add(householdId(app, "C-301"), new ResidentForm("Hoàng Thị Mới", "01/02/1991", Gender.FEMALE, "Chủ hộ", "079091123456"));
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);

        assertEquals("********3456", app.ctx.residentSearch.search("Hoàng Thị Mới").get(0).idNumberText());
        assertEquals("********3456", app.ctx.residents.listAll("Hoàng Thị Mới").get(0).view().resident().idNumber());
        assertTrue(app.ctx.residentSearch.search("079091123456").isEmpty(), "Tìm theo số đầy đủ không ra kết quả");
        assertTrue(app.ctx.residentSearch.search("3456").isEmpty(), "Tìm theo 4 ký tự cuối cũng không ra (không tìm theo số giấy tờ)");
        assertNoFullNumberInAnyList(app, "Thủ quỹ");
    }

    @Test
    @DisplayName("AC-US35-02: Thủ quỹ mở hồ sơ nhân khẩu chỉ thấy bản che dù gọi thẳng service; chưa đăng nhập bị chặn; Thủ quỹ không có ID_VIEW_FULL")
    void ac_us35_02_role_without_permission_never_gets_full_number() {
        TestApp app = PaymentTestData.demo();
        long headA101 = residentId(app, "Nguyễn Văn Mẫu");
        long wife = residentId(app, "Lê Thị Mẫu");

        assertFalse(PermissionMatrix.allows(Role.TREASURER, Permission.ID_VIEW_FULL));
        assertFalse(app.ctx.session.requireLogin().can(Permission.ID_VIEW_FULL), "Nút xem số đầy đủ không hiện với Thủ quỹ");
        Resident profile = app.ctx.residents.get(headA101);
        assertEquals("********0001", profile.idNumber(), "Hồ sơ mở bởi Thủ quỹ: bản che");
        assertEquals("Nguyễn Văn Mẫu", profile.fullName(), "Chỉ số giấy tờ bị che, thông tin khác vẫn đủ");
        assertFalse(profile.toString().contains(HEAD_A101));
        assertNull(app.ctx.residents.get(wife).idNumber(), "Chưa có số: null");

        app.ctx.auth.logout();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.residents.get(headA101));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.residentSearch.search(""));
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.residents.listAll(""));
    }

    @Test
    @DisplayName("AC-US35-02: Thủ quỹ không xuất được dữ liệu cá nhân (sao lưu bị từ chối, không tạo tệp) và không sửa được nhân khẩu để lấy số")
    void ac_us35_02_export_is_refused_for_role_without_permission() throws Exception {
        TestApp app = PaymentTestData.demo();
        assertThrows(AccessDeniedException.class, () -> app.ctx.backups.backup(dir));
        assertThrows(AccessDeniedException.class, () -> app.ctx.backups.preview(dir.resolve("khong-co.bmbak")));
        try (Stream<Path> files = Files.list(dir)) {
            assertEquals(0L, files.count(), "Không có tệp xuất nào được tạo");
        }
        long headA101 = residentId(app, "Nguyễn Văn Mẫu");
        assertThrows(AccessDeniedException.class, () -> app.ctx.residents.update(headA101, TestApp.residentForm("Nguyễn Văn Mẫu")));
        assertEquals(HEAD_A101, text(app, "SELECT id_number FROM residents WHERE id = " + headA101), "Dữ liệu không đổi");
    }

    @Test
    @DisplayName("AC-US35-03: Quản trị mở hồ sơ nhân khẩu xem được số đầy đủ; có ID_VIEW_FULL trong ma trận")
    void ac_us35_03_admin_sees_full_number_in_profile() {
        TestApp app = PaymentTestData.demo();
        long headA101 = residentId(app, "Nguyễn Văn Mẫu");
        long headA102 = residentId(app, "Trần Thị Thử");
        long wife = residentId(app, "Lê Thị Mẫu");

        app.loginAdmin();
        assertTrue(PermissionMatrix.allows(Role.ADMIN, Permission.ID_VIEW_FULL));
        assertTrue(app.ctx.session.requireLogin().can(Permission.ID_VIEW_FULL));
        assertEquals(HEAD_A101, app.ctx.residents.get(headA101).idNumber());
        assertEquals(HEAD_A102, app.ctx.residents.get(headA102).idNumber());
        assertNull(app.ctx.residents.get(wife).idNumber());
        assertEquals("********0001", app.ctx.residentSearch.search("Nguyễn Văn Mẫu").get(0).idNumberText(), "Danh sách vẫn là bản che (AC-US35-01)");

        app.ctx.auth.logout();
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);
        assertEquals("********0001", app.ctx.residents.get(headA101).idNumber(), "Cùng một hồ sơ: Thủ quỹ thấy bản che");
    }

    @Test
    @DisplayName("AC-US35-03: sửa nhân khẩu từ hồ sơ (số đầy đủ) giữ nguyên số; form mang đúng bản che cũng giữ nguyên số đang lưu")
    void ac_us35_03_edit_round_trip_keeps_stored_number() {
        TestApp app = PaymentTestData.demo();
        long headA101 = residentId(app, "Nguyễn Văn Mẫu");
        app.loginAdmin();

        Resident profile = app.ctx.residents.get(headA101);
        app.ctx.residents.update(headA101, new ResidentForm("Nguyễn Văn Mẫu Sửa", "12/03/1980", Gender.MALE, "Chủ hộ", profile.idNumber()));
        assertEquals(HEAD_A101, text(app, "SELECT id_number FROM residents WHERE id = " + headA101));

        // Biểu mẫu của người chỉ thấy bản che gửi lại đúng bản che: số đang lưu được giữ, không báo sai định dạng.
        app.ctx.residents.update(headA101, new ResidentForm("Nguyễn Văn Mẫu Hai", "12/03/1980", Gender.MALE, "Chủ hộ", "********0001"));
        assertEquals(HEAD_A101, text(app, "SELECT id_number FROM residents WHERE id = " + headA101));
        assertEquals("Nguyễn Văn Mẫu Hai", text(app, "SELECT full_name FROM residents WHERE id = " + headA101));

        // Nhập số mới hợp lệ thì đổi; chuỗi che không khớp số đang lưu thì vẫn bị từ chối như mọi chuỗi sai định dạng.
        app.ctx.residents.update(headA101, new ResidentForm("Nguyễn Văn Mẫu Hai", "12/03/1980", Gender.MALE, "Chủ hộ", "079080111222"));
        assertEquals("079080111222", text(app, "SELECT id_number FROM residents WHERE id = " + headA101));
        assertThrows(ValidationException.class, () -> app.ctx.residents.update(headA101,
                new ResidentForm("Nguyễn Văn Mẫu Hai", "12/03/1980", Gender.MALE, "Chủ hộ", "********0001")));
        assertEquals("079080111222", text(app, "SELECT id_number FROM residents WHERE id = " + headA101));
    }

    @Test
    @DisplayName("AC-US35-02: thông báo lỗi khi nhập số giấy tờ sai không chứa số đã nhập và không chứa số đầy đủ của ai")
    void ac_us35_02_error_messages_do_not_contain_numbers() {
        TestApp app = PaymentTestData.demo();
        long headA101 = residentId(app, "Nguyễn Văn Mẫu");
        app.loginAdmin();

        String typed = "9999999999999";  // 13 chữ số: sai định dạng
        ValidationException invalid = assertThrows(ValidationException.class, () -> app.ctx.residents.update(headA101,
                new ResidentForm("Nguyễn Văn Mẫu", "12/03/1980", Gender.MALE, "Chủ hộ", typed)));
        ValidationException invalidAdd = assertThrows(ValidationException.class, () -> app.ctx.residents.add(householdId(app, "A-101"),
                new ResidentForm("Người Mới", "12/03/1990", Gender.MALE, "Con", typed)));
        for (ValidationException e : List.of(invalid, invalidAdd)) {
            String all = e.getMessage() + " " + e.fieldErrors();
            assertTrue(e.fieldErrors().containsKey("idNumber"));
            assertFalse(all.contains(typed), "Thông báo lỗi không được lặp lại số đã nhập");
            for (String stored : storedNumbers(app)) {
                assertFalse(all.contains(stored), "Thông báo lỗi không được chứa số đang lưu");
            }
        }
        assertEquals(HEAD_A101, text(app, "SELECT id_number FROM residents WHERE id = " + headA101), "Lỗi thì giữ nguyên dữ liệu");

        NotFoundException missing = assertThrows(NotFoundException.class, () -> app.ctx.residents.get(987654321L));
        assertFalse(missing.getMessage().matches(".*\\d{9}.*"));
    }

    @Test
    @DisplayName("US-35: tệp sao lưu của Quản trị vẫn có số đầy đủ (không che, chỉ ghi nhận trong tài liệu); chỉ Quản trị tạo được")
    void us35_backup_file_keeps_full_numbers_and_is_admin_only() throws Exception {
        TestApp app = PaymentTestData.demo();
        app.loginAdmin();
        BackupResult backup = app.ctx.backups.backup(dir);
        String content = Files.readString(backup.file(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(content.contains(HEAD_A101), "Sao lưu phải đủ dữ liệu để khôi phục, nên có số đầy đủ (xem Luu_Y_Cho_PO_S3.md)");
        assertTrue(PermissionMatrix.allows(Role.ADMIN, Permission.BACKUP_RESTORE));
        assertFalse(PermissionMatrix.allows(Role.TREASURER, Permission.BACKUP_RESTORE));
    }
    // <<< [S3-T28] kết thúc
}
