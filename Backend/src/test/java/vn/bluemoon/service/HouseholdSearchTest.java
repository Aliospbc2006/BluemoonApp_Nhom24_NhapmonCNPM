package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;

/** [S3-T04] Test AC-US27-01..04: tìm hộ gia đình theo số căn hộ / tên chủ hộ kèm tổng số tiền còn nợ (logic ở [S3-T01] đến [S3-T03]). */
class HouseholdSearchTest {

    // >>> [S3-T04] bắt đầu: test AC-US27-01..04 trên bộ dữ liệu trình diễn (5 hộ; "Phí dịch vụ 11/2026" đã có khoản phải thu và thanh toán giả), thủ quỹ đã đăng nhập
    private static List<String> apartments(List<HouseholdSearchRow> rows) {
        return rows.stream().map(HouseholdSearchRow::apartmentNumber).toList();
    }

    private static HouseholdSearchRow only(List<HouseholdSearchRow> rows) {
        assertEquals(1, rows.size(), "Mong đợi đúng một hộ nhưng là " + apartments(rows));
        return rows.get(0);
    }

    /** Quản trị thêm vài hộ rồi đăng nhập lại bằng thủ quỹ (thủ quỹ không được thêm hộ). */
    private static void addHouseholds(TestApp app, String... apartmentAndOwner) {
        app.loginAdmin();
        for (int i = 0; i < apartmentAndOwner.length; i += 2) {
            app.ctx.households.create(new HouseholdForm(apartmentAndOwner[i], apartmentAndOwner[i + 1], "70", "0900000009"));
        }
        app.ctx.auth.login(PaymentTestData.TREASURER, PaymentTestData.TREASURER_PASSWORD);
    }

    @Test
    @DisplayName("AC-US27-01: tìm theo số căn hộ thì hiện hộ phù hợp cùng tổng số tiền còn nợ (0 nếu không nợ)")
    void ac_us27_01_search_by_apartment_shows_total_outstanding() {
        TestApp app = PaymentTestData.demo();
        HouseholdSearchService search = app.ctx.householdSearch;

        HouseholdSearchRow paidInFull = only(search.search("A-101"));
        assertEquals("Nguyễn Văn Mẫu", paidInFull.ownerName());
        PaymentTestData.assertMoney("0", paidInFull.totalOutstanding());
        assertEquals("0 đ", Money.format(paidInFull.totalOutstanding()));

        PaymentTestData.assertMoney("225000", only(search.search("A-102")).totalOutstanding());  // 325.000 phải đóng, đã nộp 100.000
        PaymentTestData.assertMoney("150000", only(search.search("B-201")).totalOutstanding());  // 450.000 phải đóng, đã nộp 200.000 + 100.000
        HouseholdSearchRow unpaid = only(search.search("B-202"));
        PaymentTestData.assertMoney("293750", unpaid.totalOutstanding());  // chưa nộp gì
        assertEquals("293.750 đ", Money.format(unpaid.totalOutstanding()));
        PaymentTestData.assertMoney("550000", only(search.search("C-301")).totalOutstanding());
    }

    @Test
    @DisplayName("AC-US27-01: số căn hộ không phân biệt hoa thường, bỏ gạch và khớp một phần; kết quả theo thứ tự căn hộ")
    void ac_us27_01_apartment_match_ignores_case_dash_and_accepts_partial() {
        TestApp app = PaymentTestData.demo();
        HouseholdSearchService search = app.ctx.householdSearch;
        assertEquals("A-101", only(search.search("a-101")).apartmentNumber());
        assertEquals("A-101", only(search.search("  a101  ")).apartmentNumber());
        assertEquals(List.of("B-201", "B-202"), apartments(search.search("B-2")));
        assertEquals(List.of("A-101", "A-102"), apartments(search.search("a-10")));
    }

    @Test
    @DisplayName("AC-US27-01: tổng nợ chỉ gồm khoản bắt buộc còn hiệu lực: khoản tự nguyện không phải nợ, thanh toán đã hủy làm nợ tăng lại")
    void ac_us27_01_outstanding_counts_only_mandatory_and_ignores_cancelled_payments() {
        TestApp app = PaymentTestData.demoWithManagementReceivables();
        HouseholdSearchService search = app.ctx.householdSearch;
        long a101 = PaymentTestData.household(app, "A-101");

        // A-101: phí dịch vụ đã đóng đủ, phí quản lý 507.500 chưa đóng; đóng góp tự nguyện 200.000 không trừ vào nợ và không là nợ.
        PaymentTestData.assertMoney("507500", only(search.search("A-101")).totalOutstanding());
        // B-202: phí dịch vụ 293.750 + phí quản lý 411.250 = 705.000 (hộ chưa đóng gì cho cả hai khoản bắt buộc; đã đóng góp tự nguyện 50.000)
        PaymentTestData.assertMoney("705000", only(search.search("B-202")).totalOutstanding());

        // Hủy thanh toán đủ 362.500 của phí dịch vụ: khoản này lại còn nợ.
        cancelServicePayment(app, a101);
        PaymentTestData.assertMoney("870000", only(search.search("A-101")).totalOutstanding());  // 507.500 + 362.500
    }

    private static void cancelServicePayment(TestApp app, long householdId) {
        long serviceFee = PaymentTestData.service(app).id();
        long paymentId = app.ctx.payments.history(householdId, serviceFee).get(0).id();
        app.ctx.payments.cancel(paymentId, "Hủy để kiểm thử tổng nợ");
    }

    @Test
    @DisplayName("AC-US27-01: tổng nợ trong kết quả trùng với PaymentService.totalOutstanding của từng hộ (cùng một quy tắc nợ)")
    void ac_us27_01_outstanding_equals_payment_service_for_every_household() {
        TestApp app = PaymentTestData.demoWithManagementReceivables();
        List<HouseholdSearchRow> rows = app.ctx.householdSearch.listAll();
        assertEquals(5, rows.size());
        for (HouseholdSearchRow row : rows) {
            BigDecimal expected = app.ctx.payments.totalOutstanding(row.id());
            assertEquals(0, expected.compareTo(row.totalOutstanding()),
                    "Hộ " + row.apartmentNumber() + ": mong đợi " + expected + " nhưng là " + row.totalOutstanding());
        }
        // cả hai đường tìm (tất cả / theo từ khóa) cùng cho số nợ
        assertEquals(0, app.ctx.householdSearch.search("C-301").get(0).totalOutstanding()
                .compareTo(app.ctx.payments.totalOutstanding(PaymentTestData.household(app, "C-301"))));
    }

    @Test
    @DisplayName("AC-US27-02: tìm theo toàn bộ hoặc một phần tên chủ hộ thì liệt kê mọi hộ có chủ hộ phù hợp")
    void ac_us27_02_search_by_owner_name_lists_every_match() {
        TestApp app = PaymentTestData.demo();
        HouseholdSearchService search = app.ctx.householdSearch;
        // Nguyễn Văn Mẫu (A-101), Lê Văn Giả (B-201), Hoàng Văn Trống (C-301)
        assertEquals(List.of("A-101", "B-201", "C-301"), apartments(search.search("Văn")));
        assertEquals(List.of("A-102", "B-202"), apartments(search.search("Thị")));
        assertEquals("B-201", only(search.search("Lê Văn Giả")).apartmentNumber());
        assertEquals("C-301", only(search.search("trống")).apartmentNumber());
    }

    @Test
    @DisplayName("AC-US27-02: tìm tên không phân biệt hoa thường và dấu tiếng Việt, kể cả chữ đ")
    void ac_us27_02_name_match_ignores_case_and_diacritics() {
        TestApp app = PaymentTestData.demo();
        addHouseholds(app, "D-401", "Đặng Văn Đức");
        HouseholdSearchService search = app.ctx.householdSearch;
        assertEquals(List.of("A-101", "B-201", "C-301", "D-401"), apartments(search.search("VAN")));
        assertEquals(List.of("A-101", "B-201", "C-301", "D-401"), apartments(search.search("văn")));
        assertEquals("A-101", only(search.search("nguyen")).apartmentNumber());
        assertEquals("D-401", only(search.search("van duc")).apartmentNumber());
        assertEquals("D-401", only(search.search("ĐỨC")).apartmentNumber());
        assertEquals("D-401", only(search.search("đặng   văn")).apartmentNumber());  // khoảng trắng thừa
    }

    @Test
    @DisplayName("AC-US27-03: không có kết quả thì danh sách rỗng và có thông báo không tìm thấy hộ nào nêu từ khóa")
    void ac_us27_03_no_result_has_not_found_message() {
        TestApp app = PaymentTestData.demo();
        HouseholdSearchService search = app.ctx.householdSearch;
        assertTrue(search.search("không có hộ này").isEmpty());
        String message = HouseholdSearchService.noResultMessage("  không có hộ này ");
        assertTrue(message.startsWith("Không tìm thấy hộ gia đình nào"), message);
        assertTrue(message.contains("\"không có hộ này\""), message);
        // ký tự % và _ là chữ thường, không khớp mọi thứ
        assertTrue(search.search("%").isEmpty());
        assertTrue(search.search("_").isEmpty());
        // số căn hộ không tồn tại
        assertTrue(search.search("Z-999").isEmpty());
    }

    @Test
    @DisplayName("AC-US27-04: không nhập từ khóa thì liệt kê tất cả hộ theo thứ tự số căn hộ")
    void ac_us27_04_listing_without_keyword_is_in_apartment_order() {
        TestApp app = PaymentTestData.demo();
        HouseholdSearchService search = app.ctx.householdSearch;
        List<String> expected = List.of("A-101", "A-102", "B-201", "B-202", "C-301");
        assertEquals(expected, apartments(search.listAll()));
        assertEquals(expected, apartments(search.search("")));
        assertEquals(expected, apartments(search.search("   ")));
        assertEquals(expected, apartments(search.search(null)));
    }

    @Test
    @DisplayName("AC-US27-04: thứ tự số căn hộ là thứ tự tự nhiên (2A trước 10A, A-9 trước A-10)")
    void ac_us27_04_apartment_order_is_natural() {
        TestApp app = PaymentTestData.demo();
        addHouseholds(app, "10A", "Chủ Mười", "2A", "Chủ Hai", "A-9", "Chủ Chín", "A-10", "Chủ Mười A");
        List<String> order = apartments(app.ctx.householdSearch.listAll());
        assertTrue(order.indexOf("2A") < order.indexOf("10A"), order.toString());
        assertTrue(order.indexOf("A-9") < order.indexOf("A-10"), order.toString());
        assertTrue(order.indexOf("A-10") < order.indexOf("A-101"), order.toString());
        assertTrue(order.indexOf("A-101") < order.indexOf("B-201"), order.toString());
        assertEquals(9, order.size());

        assertTrue(HouseholdSearchService.naturalCompare("2A", "10A") < 0);
        assertTrue(HouseholdSearchService.naturalCompare("A-010", "A-10") == 0);
        assertTrue(HouseholdSearchService.naturalCompare("a-1", "A-1") == 0);
        assertTrue(HouseholdSearchService.naturalCompare("A-1", "A-1B") < 0);
    }

    @Test
    @DisplayName("AC-US27-04: chưa có hộ nào thì danh sách rỗng, không lỗi; tổng nợ của mọi hộ đều có giá trị (không null)")
    void ac_us27_04_empty_system_and_every_row_has_outstanding() {
        TestApp empty = TestApp.create();
        empty.loginAdmin();
        assertTrue(empty.ctx.householdSearch.listAll().isEmpty());
        assertTrue(empty.ctx.householdSearch.search("A").isEmpty());

        TestApp app = PaymentTestData.demo();
        for (HouseholdSearchRow row : app.ctx.householdSearch.listAll()) {
            assertFalse(row.totalOutstanding() == null);
            assertTrue(row.totalOutstanding().signum() >= 0);
        }
    }

    @Test
    @DisplayName("Quyền: chưa đăng nhập bị từ chối; Thủ quỹ và Quản trị được tìm hộ")
    void search_requires_login_and_household_view() {
        TestApp app = TestApp.create();
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.householdSearch.listAll());
        assertThrows(AuthenticationRequiredException.class, () -> app.ctx.householdSearch.search("A"));

        TestApp demo = PaymentTestData.demo();  // thủ quỹ
        assertEquals(5, demo.ctx.householdSearch.listAll().size());
        demo.loginAdmin();
        assertEquals(5, demo.ctx.householdSearch.listAll().size());
    }

    @Test
    @DisplayName("Chuẩn hóa chữ tìm kiếm: bỏ dấu, kể cả đ, hạ chữ thường, gộp khoảng trắng; compact bỏ gạch và khoảng trắng")
    void search_text_folding() {
        assertEquals("nguyen duc", SearchText.fold("  Nguyễn   ĐỨC "));
        assertEquals("dang", SearchText.fold("Đặng"));
        assertEquals("", SearchText.fold(null));
        assertEquals("", SearchText.fold("   "));
        assertEquals("a101", SearchText.compact(SearchText.fold("A-101")));
        assertEquals("a101", SearchText.compact(SearchText.fold(" a 101 ")));
        assertEquals("", SearchText.compact("-- "));
    }
    // <<< [S3-T04] kết thúc
}
