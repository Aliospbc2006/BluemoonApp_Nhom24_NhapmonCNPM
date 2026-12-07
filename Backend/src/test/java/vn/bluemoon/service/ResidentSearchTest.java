package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.bluemoon.service.PaymentTestData.household;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Gender;
import vn.bluemoon.model.ResidentStatus;

/**
 * [S3-T21] Test AC-US28-01..02: tìm nhân khẩu theo họ tên và thông tin cơ bản, kết quả kèm hộ gia đình (logic ở [S3-T19], màn hình ở [S3-T20]).
 * Chạy ở tầng service trên bộ dữ liệu trình diễn (5 hộ, 10 nhân khẩu; xem {@link PaymentTestData}) cộng thêm vài nhân khẩu ở nhiều hộ do Quản trị thêm,
 * thủ quỹ đã đăng nhập. Giao diện Swing không được test tự động.
 */
class ResidentSearchTest {

    // >>> [S3-T21] bắt đầu: test AC-US28-01..02 (tìm theo họ tên không phân biệt hoa thường và dấu, kèm hộ của từng nhân khẩu, thông báo không tìm thấy)
    private static List<String> names(List<ResidentSearchRow> rows) {
        return rows.stream().map(ResidentSearchRow::fullName).toList();
    }

    private static ResidentSearchRow only(List<ResidentSearchRow> rows) {
        assertEquals(1, rows.size(), "Mong đợi đúng một nhân khẩu nhưng là " + names(rows));
        return rows.get(0);
    }

    /**
     * Dữ liệu trình diễn có thủ quỹ đăng nhập; Quản trị thêm: "Nguyễn Văn An" vào C-301, "Nguyễn Thị Hoa" vào B-202 và "Đặng Văn Bình" vào A-102, rồi đăng nhập lại bằng thủ quỹ.
     */
    private static TestApp appWithResidentsInManyHouseholds() {
        TestApp app = PaymentTestData.demo();
        app.loginAdmin();
        app.ctx.residents.add(household(app, "C-301"), new ResidentForm("Nguyễn Văn An", "01/02/1988", Gender.MALE, "Chủ hộ", "079088000111"));
        app.ctx.residents.add(household(app, "B-202"), new ResidentForm("Nguyễn Thị Hoa", "20/06/1995", Gender.FEMALE, "Em", null));
        app.ctx.residents.add(household(app, "A-102"), new ResidentForm("Đặng Văn Bình", "09/09/1999", Gender.MALE, "Khác", null));
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);
        return app;
    }

    @Test
    @DisplayName("AC-US28-01: tìm theo một phần họ tên liệt kê mọi nhân khẩu phù hợp ở nhiều hộ cùng số căn hộ của từng hộ")
    void ac_us28_01_partial_name_lists_every_match_with_household_apartment() {
        TestApp app = appWithResidentsInManyHouseholds();
        List<ResidentSearchRow> rows = app.ctx.residentSearch.search("Nguyễn");

        // Theo họ tên (không dấu): "Nguyễn Minh Mẫu" < "Nguyễn Thị Hoa" < "Nguyễn Văn An" < "Nguyễn Văn Mẫu"
        assertEquals(List.of("Nguyễn Minh Mẫu", "Nguyễn Thị Hoa", "Nguyễn Văn An", "Nguyễn Văn Mẫu"), names(rows));
        assertEquals(List.of("A-101", "B-202", "C-301", "A-101"), rows.stream().map(ResidentSearchRow::apartmentNumber).toList());
        assertEquals(List.of("Nguyễn Văn Mẫu", "Phạm Thị Ví Dụ", "Hoàng Văn Trống", "Nguyễn Văn Mẫu"),
                rows.stream().map(ResidentSearchRow::ownerName).toList());
        assertEquals("C-301 (chủ hộ Hoàng Văn Trống)", rows.get(2).householdText());
    }

    @Test
    @DisplayName("AC-US28-01: hộ của mỗi kết quả đúng là hộ thật của nhân khẩu đó (mã hộ khớp dữ liệu nhân khẩu)")
    void ac_us28_01_household_of_each_result_is_the_real_household() {
        TestApp app = appWithResidentsInManyHouseholds();
        List<ResidentSearchRow> everyone = app.ctx.residentSearch.search("");
        assertEquals(13, everyone.size());  // 10 nhân khẩu trình diễn + 3 nhân khẩu thêm vào
        for (ResidentSearchRow row : everyone) {
            long realHousehold = app.ctx.residents.get(row.residentId()).householdId();
            assertEquals(realHousehold, row.householdId(), row.fullName());
            assertEquals(app.ctx.households.get(realHousehold).apartmentNumber(), row.apartmentNumber(), row.fullName());
            assertEquals(app.ctx.households.get(realHousehold).ownerName(), row.ownerName(), row.fullName());
        }
    }

    @Test
    @DisplayName("AC-US28-01: không phân biệt hoa thường và dấu: 'nguyen van', 'NGUYỄN VĂN', 'dang', 'ĐẶNG' đều tìm được")
    void ac_us28_01_case_and_diacritic_insensitive() {
        TestApp app = appWithResidentsInManyHouseholds();
        List<String> expected = List.of("Nguyễn Văn An", "Nguyễn Văn Mẫu");
        assertEquals(expected, names(app.ctx.residentSearch.search("nguyen van")));
        assertEquals(expected, names(app.ctx.residentSearch.search("NGUYỄN VĂN")));
        assertEquals(expected, names(app.ctx.residentSearch.search("  nguyễn   VAN  ")));  // khoảng trắng thừa cũng được
        assertEquals(List.of("Đặng Văn Bình"), names(app.ctx.residentSearch.search("dang")));
        assertEquals(List.of("Đặng Văn Bình"), names(app.ctx.residentSearch.search("ĐẶNG")));
        assertEquals("A-102", only(app.ctx.residentSearch.search("dang van binh")).apartmentNumber());
        assertEquals(3, app.ctx.residentSearch.search("mau").size());  // "Mẫu" của cả ba người hộ A-101
    }

    @Test
    @DisplayName("AC-US28-01: nhân khẩu đã rời đi vẫn được tìm thấy kèm trạng thái, hộ vẫn là hộ cũ")
    void ac_us28_01_resident_who_left_is_found_with_status() {
        TestApp app = PaymentTestData.demo();
        List<ResidentSearchRow> rows = app.ctx.residentSearch.search("thử");

        assertEquals(List.of("Trần Thị Thử", "Trần Văn Thử"), names(rows));
        assertEquals(List.of("A-102", "A-102"), rows.stream().map(ResidentSearchRow::apartmentNumber).toList());
        assertEquals(ResidentStatus.RESIDING, rows.get(0).status());
        assertEquals(ResidentStatus.LEFT, rows.get(1).status());  // chuyển đi 01/09/2026
    }

    @Test
    @DisplayName("AC-US28-01: thông tin cơ bản: tìm theo ngày sinh dd/MM/yyyy và theo số căn hộ (kể cả 'b202' không dấu gạch); hộ khác không lẫn vào")
    void ac_us28_01_basic_information_date_of_birth_and_apartment() {
        TestApp app = PaymentTestData.demo();
        ResidentSearchRow byBirthday = only(app.ctx.residentSearch.search("12/03/1980"));
        assertEquals("Nguyễn Văn Mẫu", byBirthday.fullName());
        assertEquals("A-101", byBirthday.apartmentNumber());
        assertEquals(Gender.MALE, byBirthday.gender());
        assertEquals("Chủ hộ", byBirthday.relationToOwner());
        assertEquals(java.time.LocalDate.of(1980, 3, 12), byBirthday.dateOfBirth());

        assertEquals(List.of("Phạm Thị Ví Dụ", "Phạm Văn Cháu Ví Dụ"), names(app.ctx.residentSearch.search("B-202")));
        assertEquals(List.of("Phạm Thị Ví Dụ", "Phạm Văn Cháu Ví Dụ"), names(app.ctx.residentSearch.search("b202")));
    }

    @Test
    @DisplayName("Từ khóa rỗng trả về mọi nhân khẩu; số giấy tờ không phải là điều kiện tìm; chữ hiển thị số giấy tờ chỉ có ở người có số")
    void empty_query_lists_everyone_and_id_number_is_not_searchable() {
        TestApp app = PaymentTestData.demo();
        assertEquals(10, app.ctx.residentSearch.search("").size());
        assertEquals(10, app.ctx.residentSearch.search("   ").size());
        assertEquals(10, app.ctx.residentSearch.search(null).size());

        assertTrue(app.ctx.residentSearch.search("001080000001").isEmpty(), "Không tìm theo số giấy tờ (xem Luu_Y_Cho_PO_S3.md)");
        ResidentSearchRow withId = only(app.ctx.residentSearch.search("Nguyễn Văn Mẫu"));
        ResidentSearchRow withoutId = only(app.ctx.residentSearch.search("Lê Thị Mẫu"));
        // Chỉ kiểm tra đuôi số và việc rỗng: để S3-T26 đổi cách hiển thị (che số) mà test này vẫn đúng
        assertTrue(withId.idNumberText().endsWith("0001"), withId.idNumberText());
        assertEquals("", withoutId.idNumberText());
    }

    @Test
    @DisplayName("AC-US28-02: không có kết quả phù hợp thì danh sách rỗng và có thông báo không tìm thấy nhân khẩu nào")
    void ac_us28_02_no_match_gives_empty_list_and_message() {
        TestApp app = PaymentTestData.demo();
        List<ResidentSearchRow> rows = app.ctx.residentSearch.search("Zzz Không Có Người Này");

        assertTrue(rows.isEmpty());
        String message = ResidentSearchService.noResultMessage("Zzz Không Có Người Này");
        assertTrue(message.contains("Không tìm thấy nhân khẩu nào"), message);
        assertTrue(message.contains("Zzz Không Có Người Này"), message);
        assertEquals(ResidentSearchService.noResultMessage("  abc "), ResidentSearchService.noResultMessage("abc"));
    }

    @Test
    @DisplayName("AC-US28-02: ký tự % và _ là chữ thường (không phải ký tự đại diện) nên không khớp nhân khẩu nào")
    void ac_us28_02_wildcards_are_plain_text() {
        TestApp app = PaymentTestData.demo();
        assertTrue(app.ctx.residentSearch.search("%").isEmpty());
        assertTrue(app.ctx.residentSearch.search("_").isEmpty());
        assertTrue(app.ctx.residentSearch.search("Nguyễn%").isEmpty());
    }

    @Test
    @DisplayName("Quyền: chưa đăng nhập bị từ chối; thủ quỹ và Quản trị (đều có RESIDENT_VIEW) tìm được")
    void access_requires_login_and_resident_view() {
        TestApp anonymous = TestApp.create();
        assertThrows(AuthenticationRequiredException.class, () -> anonymous.ctx.residentSearch.search("a"));

        TestApp app = PaymentTestData.demo();
        assertTrue(PermissionMatrix.allows(vn.bluemoon.model.Role.TREASURER, Permission.RESIDENT_VIEW));
        assertFalse(app.ctx.residentSearch.search("Mẫu").isEmpty());
        app.loginAdmin();
        assertEquals(3, app.ctx.residentSearch.search("Mẫu").size());
    }
    // <<< [S3-T21] kết thúc
}
