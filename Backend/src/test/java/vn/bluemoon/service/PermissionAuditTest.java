package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vn.bluemoon.TestApp;
import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.FeeStatus;
import vn.bluemoon.model.FeeType;
import vn.bluemoon.model.Role;

/**
 * [S3-T38] Rà soát phân quyền: mỗi hàm công khai của mọi service (đi qua {@code AppContext}) được GỌI THẬT với ba trạng thái (chưa đăng nhập, Thủ quỹ, Quản trị)
 * và kết quả phải đúng ma trận: chưa đăng nhập thì {@code AuthenticationRequiredException}; Thủ quỹ thiếu một quyền cần thiết thì {@code AccessDeniedException};
 * còn lại không được bị hai lỗi này. Danh sách hàm lấy bằng phản chiếu nên hàm mới thêm ở sprint sau mà chưa có trong bảng quyền dưới đây sẽ làm test đỏ.
 * Thêm vào đó so điều kiện hiện / ẩn menu và nút của giao diện (đọc văn bản mã nguồn Frontend) với quyền mà service của từng màn hình đòi hỏi.
 * <p>Giới hạn đã biết: Quản trị có MỌI quyền nên hai quyền dùng chung (ví dụ FEE_VIEW và REPORT_VIEW, Thủ quỹ đều có) không phân biệt được bằng cách gọi thật;
 * phần đó được kiểm bằng bảng quyền viết tay từ việc đọc mã (docs/Ma_Tran_Vai_Tro_S3.md, cột "hàm service kiểm quyền").
 */
class PermissionAuditTest {

    // >>> [S3-T38] bắt đầu: kiểm toán quyền theo hàm service (gọi thật với 3 trạng thái), ma trận và điều kiện hiện / ẩn menu, nút của giao diện
    private static final Set<Permission> NONE = EnumSet.noneOf(Permission.class);
    /** Quyền của Thủ quỹ theo docs/Ma_Tran_Vai_Tro_S3.md (viết tay, độc lập với {@link PermissionMatrix} để bắt việc sửa ma trận sai). */
    private static final Set<Permission> TREASURER_PERMISSIONS = EnumSet.of(Permission.HOUSEHOLD_VIEW, Permission.RESIDENT_VIEW,
            Permission.FEE_VIEW, Permission.PAYMENT_RECORD, Permission.REPORT_VIEW);

    /** Hàm công khai của service cố ý KHÔNG kiểm quyền (có lý do): đăng nhập và đăng xuất chạy khi chưa có phiên. */
    private static final Set<String> NO_PERMISSION_BY_DESIGN = Set.of("auth.login(String,String)", "auth.logout()");

    /** Hàm công khai nhận {@code java.sql.Connection}: hàm nội bộ cho giao dịch của service khác, không có đường gọi từ giao diện, không tự kiểm quyền. */
    private static final Set<String> INTERNAL_WITH_CONNECTION = Set.of(
            "fees.requireActive(Connection,long)", "fees.currentUnitPrice(Connection,long)", "fees.latestUnitPrice(Connection,long)",
            "fees.unitPriceAt(Connection,long,LocalDateTime)", "payments.balanceOfReceivable(Connection,long)");

    /** Quyền mỗi hàm service đòi hỏi (đọc từ mã nguồn, xem cột "hàm service kiểm quyền" trong docs/Ma_Tran_Vai_Tro_S3.md). Rỗng = chỉ cần đăng nhập. */
    private static final Map<String, Set<Permission>> REQUIRED = new LinkedHashMap<>();

    private static void need(String key, Permission... permissions) {
        REQUIRED.put(key, permissions.length == 0 ? NONE : EnumSet.copyOf(Arrays.asList(permissions)));
    }

    static {
        need("auth.changePassword(String,String,String)");
        for (String key : List.of("accounts.list()", "accounts.create(String,String,Role,String)", "accounts.assignRole(long,Role)",
                "accounts.listDetailed()", "accounts.deactivate(long)", "accounts.reactivate(long)", "accounts.resetPassword(long,String,String)")) {
            need(key, Permission.ACCOUNT_MANAGE);
        }
        need("households.create(HouseholdForm)", Permission.HOUSEHOLD_EDIT);
        need("households.update(long,HouseholdForm)", Permission.HOUSEHOLD_EDIT);
        need("households.search(String)", Permission.HOUSEHOLD_VIEW);
        need("households.get(long)", Permission.HOUSEHOLD_VIEW);
        need("households.getDetail(long)", Permission.HOUSEHOLD_VIEW);
        need("residents.add(long,ResidentForm)", Permission.RESIDENT_EDIT);
        need("residents.update(long,ResidentForm)", Permission.RESIDENT_EDIT);
        need("residents.get(long)", Permission.RESIDENT_VIEW);  // số giấy tờ đầy đủ chỉ có khi thêm ID_VIEW_FULL (kiểm ở test riêng)
        need("residents.listByHousehold(long)", Permission.RESIDENT_VIEW);
        need("residents.listAll(String)", Permission.RESIDENT_VIEW);
        need("movements.record(long,MovementForm)", Permission.MOVEMENT_RECORD);
        need("movements.recordArrival(long,ResidentForm,MovementForm)", Permission.MOVEMENT_RECORD, Permission.RESIDENT_EDIT);
        need("movements.history(long)", Permission.RESIDENT_VIEW);
        need("periods.record(long,TemporaryPeriodForm)", Permission.TEMP_PERIOD_RECORD);
        need("periods.list(long)", Permission.RESIDENT_VIEW);
        need("fees.create(FeeForm)", Permission.FEE_EDIT);
        need("fees.list(FeeType,FeeStatus)", Permission.FEE_VIEW);
        need("fees.listSelectable()", Permission.FEE_VIEW);
        need("fees.get(long)", Permission.FEE_VIEW);
        need("fees.currentUnitPrice(long)", Permission.FEE_VIEW);
        need("fees.priceHistory(long)", Permission.FEE_VIEW);
        need("fees.update(long,FeeUpdateForm)", Permission.FEE_EDIT);  // đổi đơn giá cần thêm PRICE_EDIT (kiểm có điều kiện, xem FeeService.update)
        need("fees.deactivate(long)", Permission.FEE_EDIT);
        need("fees.reactivate(long)", Permission.FEE_EDIT);
        need("fees.delete(long)", Permission.FEE_EDIT);
        need("receivables.generate(long)", Permission.FEE_EDIT);
        for (String key : List.of("receivables.listByFee(long)", "receivables.listByHousehold(long)", "receivables.find(long,long)",
                "receivables.get(long)", "receivables.explain(long)")) {
            need(key, Permission.FEE_VIEW);
        }
        need("payments.record(PaymentForm)", Permission.PAYMENT_RECORD);
        need("payments.suggestForm(long,long)", Permission.PAYMENT_RECORD);
        need("payments.edit(long,PaymentEditForm)", Permission.PAYMENT_RECORD);
        need("payments.cancel(long,String)", Permission.PAYMENT_RECORD);
        need("payments.receipt(long)", Permission.PAYMENT_RECORD);
        for (String key : List.of("payments.balanceOf(long,long)", "payments.balancesOfHousehold(long)", "payments.balancesOfFee(long)",
                "payments.history(Long,Long)", "payments.get(long)", "payments.outstandingDues(Long)", "payments.totalOutstanding(long)",
                "payments.revisions(Long,Long)", "payments.revisionsOf(long)")) {
            need(key, Permission.FEE_VIEW);
        }
        need("householdSearch.listAll()", Permission.HOUSEHOLD_VIEW);
        need("householdSearch.search(String)", Permission.HOUSEHOLD_VIEW);
        need("householdFees.overview(long)", Permission.HOUSEHOLD_VIEW, Permission.FEE_VIEW);
        need("householdFees.paymentHistory(long)", Permission.HOUSEHOLD_VIEW, Permission.FEE_VIEW);
        need("unpaidHouseholds.list(long)", Permission.HOUSEHOLD_VIEW, Permission.FEE_VIEW);
        for (String key : List.of("feeStatistics.byFee()", "feeStatistics.forFee(long)", "feeStatistics.total()", "feeStatistics.byMonth()",
                "feeStatistics.forMonth(YearMonth)", "contributions.periods()", "contributions.forFee(long)")) {
            need(key, Permission.REPORT_VIEW, Permission.FEE_VIEW);
        }
        need("residentSearch.search(String)", Permission.RESIDENT_VIEW);
        need("backups.backup(Path)", Permission.BACKUP_RESTORE);
        need("backups.preview(Path)", Permission.BACKUP_RESTORE);
        need("backups.restore(Path,boolean)", Permission.BACKUP_RESTORE);
        // <<< [S3-T38] kết thúc
        // >>> [S3-T41] bắt đầu: hàm mới của khối 9 (xem trước kèm danh sách tài khoản trong tệp sao lưu)
        need("backups.previewDetails(Path)", Permission.BACKUP_RESTORE);
        // <<< [S3-T41] kết thúc
        // >>> [S3-T38] bắt đầu: hết bảng quyền theo hàm service
    }

    @TempDir
    Path dir;

    private record Discovered(String key, Object target, Method method) {
    }

    private static String simple(Class<?> type) {
        return type.getSimpleName();
    }

    /** Mọi hàm công khai (không tĩnh) của các service gắn ở {@code AppContext}, trừ phiên và bộ lập lịch (không phải service nghiệp vụ). */
    private static List<Discovered> discover(AppContext ctx) throws IllegalAccessException {
        List<Discovered> found = new ArrayList<>();
        for (Field field : AppContext.class.getFields()) {
            Class<?> type = field.getType();
            if (!type.getPackageName().equals("vn.bluemoon.service") || type == SessionContext.class || type == BackupScheduler.class) {
                continue;
            }
            Object target = field.get(ctx);
            for (Method m : type.getDeclaredMethods()) {
                if (!Modifier.isPublic(m.getModifiers()) || Modifier.isStatic(m.getModifiers()) || m.isSynthetic()) {
                    continue;
                }
                String params = Arrays.stream(m.getParameterTypes()).map(PermissionAuditTest::simple).collect(Collectors.joining(","));
                found.add(new Discovered(field.getName() + "." + m.getName() + "(" + params + ")", target, m));
            }
        }
        return found;
    }

    private Object dummy(Class<?> type) {
        if (type == long.class || type == Long.class) {
            return type == long.class ? (Object) 9999L : null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == String.class) {
            return "x";
        }
        if (type == Role.class) {
            return Role.TREASURER;
        }
        if (type == Path.class) {
            return dir.resolve("khong-ton-tai.bmbak");
        }
        if (type == YearMonth.class) {
            return YearMonth.of(2026, 11);
        }
        if (type == HouseholdForm.class) {
            return new HouseholdForm("x", "x", "x", "x");
        }
        if (type == ResidentForm.class) {
            return new ResidentForm("x", "x", null, "x", null);
        }
        if (type == MovementForm.class) {
            return new MovementForm(null, "x", null);
        }
        if (type == TemporaryPeriodForm.class) {
            return new TemporaryPeriodForm(null, "x", "x", "x");
        }
        if (type == FeeForm.class) {
            return new FeeForm("x", null, "x", null, "x", "x");
        }
        if (type == FeeUpdateForm.class) {
            return new FeeUpdateForm("x", "x");
        }
        if (type == PaymentForm.class) {
            return new PaymentForm(null, null, "x", "x", null);
        }
        if (type == PaymentEditForm.class) {
            return new PaymentEditForm("x", "x", null, "x");
        }
        if (type == FeeType.class || type == FeeStatus.class) {
            return null;
        }
        throw new IllegalStateException("Chưa có giá trị mẫu cho kiểu tham số " + type.getName() + "; hãy bổ sung vào PermissionAuditTest.dummy");
    }

    private Throwable call(Discovered d) throws IllegalAccessException {
        Object[] args = Arrays.stream(d.method().getParameterTypes()).map(this::dummy).toArray();
        try {
            d.method().invoke(d.target(), args);
            return null;
        } catch (InvocationTargetException e) {
            return e.getCause();
        }
    }

    private static boolean isAccessDenied(Throwable t) {
        return t instanceof AccessDeniedException;
    }

    private static boolean isLoginRequired(Throwable t) {
        return t instanceof AuthenticationRequiredException;
    }

    // ---------- 1. phạm vi: không sót hàm nào ----------

    @Test
    @DisplayName("T38: mọi hàm công khai của service đều có trong bảng quyền (hàm mới thêm mà chưa rà quyền sẽ làm test này đỏ); hàm nội bộ nhận Connection được liệt kê rõ")
    void every_public_service_function_is_in_the_permission_table() throws Exception {
        TestApp app = TestApp.create();
        Set<String> discovered = new TreeSet<>();
        Set<String> internals = new TreeSet<>();
        for (Discovered d : discover(app.ctx)) {
            if (Arrays.stream(d.method().getParameterTypes()).anyMatch(t -> t == java.sql.Connection.class)) {
                internals.add(d.key());
            } else {
                discovered.add(d.key());
            }
        }
        assertEquals(new TreeSet<>(INTERNAL_WITH_CONNECTION), internals, "danh sách hàm nội bộ nhận Connection đã đổi: hãy rà lại quyền");
        Set<String> expected = new TreeSet<>(REQUIRED.keySet());
        expected.addAll(NO_PERMISSION_BY_DESIGN);
        Set<String> missing = new TreeSet<>(discovered);
        missing.removeAll(expected);
        Set<String> stale = new TreeSet<>(expected);
        stale.removeAll(discovered);
        assertTrue(missing.isEmpty(), "hàm service chưa có trong bảng quyền của test (hãy rà quyền rồi thêm): " + missing);
        assertTrue(stale.isEmpty(), "bảng quyền có hàm không còn tồn tại: " + stale);
        assertTrue(REQUIRED.size() >= 60, "số hàm được rà: " + REQUIRED.size());
    }

    @Test
    @DisplayName("T38: hàm nội bộ nhận Connection không có đường gọi nào từ giao diện (Frontend) và BackupService.writeBackup không công khai (chỉ bộ lập lịch gọi, không có phiên)")
    void internal_functions_are_unreachable_from_the_ui() throws Exception {
        Method writeBackup = Arrays.stream(BackupService.class.getDeclaredMethods()).filter(m -> m.getName().equals("writeBackup")).findFirst().orElseThrow();
        assertFalse(Modifier.isPublic(writeBackup.getModifiers()), "writeBackup phải là hàm trong gói (không công khai)");
        Path ui = Path.of("../Frontend/src/main/java/vn/bluemoon/ui");
        Assumptions.assumeTrue(Files.isDirectory(ui), "không thấy mã nguồn Frontend (chạy riêng Backend)");
        List<String> forbidden = List.of(".requireActive(", ".latestUnitPrice(", ".unitPriceAt(", ".balanceOfReceivable(", ".writeBackup(");
        try (var files = Files.list(ui)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String text = Files.readString(file);
                for (String name : forbidden) {
                    assertFalse(text.contains(name), file.getFileName() + " gọi hàm nội bộ " + name);
                }
                assertFalse(Pattern.compile("fees\\.currentUnitPrice\\(\\s*\\w+\\s*,").matcher(text).find(), file.getFileName() + " gọi bản có Connection của currentUnitPrice");
            }
        }
    }

    // ---------- 2. ma trận vai trò ----------

    @Test
    @DisplayName("T38: PermissionMatrix khớp bảng viết tay: Quản trị có mọi quyền, Thủ quỹ đúng năm quyền xem và ghi thanh toán")
    void matrix_matches_the_document() {
        assertEquals(EnumSet.allOf(Permission.class), PermissionMatrix.permissionsOf(Role.ADMIN));
        assertEquals(TREASURER_PERMISSIONS, PermissionMatrix.permissionsOf(Role.TREASURER));
        // Mọi quyền của enum đều được ít nhất một hàm service đòi hỏi hoặc kiểm riêng (không có quyền "chết").
        Set<Permission> used = EnumSet.noneOf(Permission.class);
        REQUIRED.values().forEach(used::addAll);
        used.add(Permission.ID_VIEW_FULL);  // ResidentService.get quyết định nội dung trả về theo quyền này
        used.add(Permission.PRICE_EDIT);    // FeeService.update kiểm khi đổi đơn giá
        assertEquals(EnumSet.allOf(Permission.class), used, "có quyền không hàm service nào dùng");
    }

    // ---------- 3. gọi thật với ba trạng thái ----------

    @Test
    @DisplayName("T38: chưa đăng nhập, mọi hàm service (trừ đăng nhập / đăng xuất) ném AuthenticationRequiredException")
    void not_logged_in_every_function_requires_login() throws Exception {
        TestApp app = TestApp.create();
        List<String> wrong = new ArrayList<>();
        int checked = 0;
        for (Discovered d : discover(app.ctx)) {
            if (!REQUIRED.containsKey(d.key())) {
                continue;
            }
            Throwable t = call(d);
            checked++;
            if (!isLoginRequired(t)) {
                wrong.add(d.key() + " -> " + (t == null ? "không lỗi" : t.getClass().getSimpleName() + ": " + t.getMessage()));
            }
        }
        assertEquals(REQUIRED.size(), checked);
        assertTrue(wrong.isEmpty(), "hàm không chặn người chưa đăng nhập: " + wrong);
    }

    @Test
    @DisplayName("T38: Thủ quỹ bị AccessDeniedException ở đúng các hàm thiếu quyền và KHÔNG bị chặn ở các hàm đủ quyền")
    void treasurer_is_denied_exactly_where_a_permission_is_missing() throws Exception {
        TestApp app = TestApp.create();
        app.addAccount("thu.quy", Role.TREASURER, "MatKhau#Thuquy1");
        app.ctx.auth.login("thu.quy", "MatKhau#Thuquy1");
        List<String> wrong = new ArrayList<>();
        Map<String, String> table = new TreeMap<>();
        for (Discovered d : discover(app.ctx)) {
            Set<Permission> required = REQUIRED.get(d.key());
            if (required == null) {
                continue;
            }
            boolean shouldBeDenied = !TREASURER_PERMISSIONS.containsAll(required);
            Throwable t = call(d);
            table.put(d.key(), isAccessDenied(t) ? "chặn" : "cho phép");
            if (isLoginRequired(t)) {
                wrong.add(d.key() + " -> báo chưa đăng nhập dù đã đăng nhập");
            } else if (shouldBeDenied != isAccessDenied(t)) {
                wrong.add(d.key() + " -> mong đợi " + (shouldBeDenied ? "chặn" : "cho phép") + " nhưng " + (t == null ? "không lỗi" : t.getClass().getSimpleName()));
            }
        }
        assertTrue(wrong.isEmpty(), "Thủ quỹ sai quyền ở: " + wrong);
        assertEquals(REQUIRED.size(), table.size());
        assertTrue(table.values().stream().anyMatch("chặn"::equals) && table.values().stream().anyMatch("cho phép"::equals));
    }

    @Test
    @DisplayName("T38: Quản trị không bao giờ bị chặn ở hàm service nào (mọi lỗi nếu có chỉ là lỗi dữ liệu mẫu)")
    void admin_is_never_denied() throws Exception {
        TestApp app = TestApp.create();
        app.loginAdmin();
        List<String> wrong = new ArrayList<>();
        for (Discovered d : discover(app.ctx)) {
            if (!REQUIRED.containsKey(d.key())) {
                continue;
            }
            Throwable t = call(d);
            if (isAccessDenied(t) || isLoginRequired(t)) {
                wrong.add(d.key() + " -> " + t.getClass().getSimpleName());
            }
            if (app.ctx.session.current().isEmpty()) {
                app.loginAdmin();  // một hàm mẫu (ví dụ khôi phục) kết thúc phiên: đăng nhập lại để kiểm tiếp
            }
        }
        assertTrue(wrong.isEmpty(), "Quản trị bị chặn ở: " + wrong);
    }

    @Test
    @DisplayName("T38: Thủ quỹ đọc hồ sơ nhân khẩu chỉ nhận bản che, Quản trị nhận số đầy đủ (quyền ID_VIEW_FULL kiểm trong service, không chỉ ở giao diện)")
    void id_view_full_is_enforced_in_service() {
        TestApp app = TestApp.create();
        app.addAccount("thu.quy", Role.TREASURER, "MatKhau#Thuquy1");
        app.loginAdmin();
        long household = app.household("A-101").id();
        long resident = app.ctx.residents.add(household, new ResidentForm("Nguyễn Văn Mẫu", "15/05/1990", vn.bluemoon.model.Gender.MALE, "Chủ hộ", "079090123456")).id();
        assertEquals("079090123456", app.ctx.residents.get(resident).idNumber());
        app.ctx.auth.login("thu.quy", "MatKhau#Thuquy1");
        assertEquals(IdNumberMask.mask("079090123456"), app.ctx.residents.get(resident).idNumber());
    }

    // ---------- 4. giao diện: menu và nút ----------

    /** Hàm service mà MÀN HÌNH tải khi mở (đọc từ mã Frontend); quyền cần để màn hình dùng được = hợp quyền của các hàm này. */
    private static final Map<String, List<String>> SCREEN_LOADS = new LinkedHashMap<>();

    static {
        SCREEN_LOADS.put("households", List.of("households.search(String)"));
        SCREEN_LOADS.put("residents", List.of("residents.listAll(String)"));
        SCREEN_LOADS.put("fees", List.of("fees.list(FeeType,FeeStatus)"));
        SCREEN_LOADS.put("receivables", List.of("fees.list(FeeType,FeeStatus)", "payments.balancesOfFee(long)", "receivables.listByFee(long)"));
        SCREEN_LOADS.put("payments", List.of("fees.list(FeeType,FeeStatus)", "payments.balancesOfFee(long)", "payments.history(Long,Long)"));
        SCREEN_LOADS.put("paymentHistory", List.of("fees.list(FeeType,FeeStatus)", "payments.history(Long,Long)"));
        SCREEN_LOADS.put("unpaid", List.of("fees.list(FeeType,FeeStatus)", "unpaidHouseholds.list(long)"));
        SCREEN_LOADS.put("search", List.of("householdSearch.listAll()", "householdSearch.search(String)"));
        SCREEN_LOADS.put("stats", List.of("feeStatistics.byFee()", "feeStatistics.byMonth()", "feeStatistics.total()"));
        SCREEN_LOADS.put("contributions", List.of("contributions.periods()", "contributions.forFee(long)"));
        SCREEN_LOADS.put("residentSearch", List.of("residentSearch.search(String)"));
    }

    private static final Path MAIN_FRAME = Path.of("../Frontend/src/main/java/vn/bluemoon/ui/MainFrame.java");

    /** Đọc MainFrame: khóa màn hình -> các quyền trong điều kiện {@code if (session.can(...) && ...)} bọc {@code addScreen}. */
    private static Map<String, Set<Permission>> parseMenuConditions(String source) {
        Map<String, Set<Permission>> menu = new LinkedHashMap<>();
        Matcher m = Pattern.compile("if \\(((?:session\\.can\\(Permission\\.\\w+\\)(?:\\s*&&\\s*)?)+)\\)\\s*\\{[^}]*?addScreen\\(functions,\\s*\"(\\w+)\"").matcher(source);
        while (m.find()) {
            Set<Permission> permissions = EnumSet.noneOf(Permission.class);
            Matcher p = Pattern.compile("Permission\\.(\\w+)").matcher(m.group(1));
            while (p.find()) {
                permissions.add(Permission.valueOf(p.group(1)));
            }
            menu.put(m.group(2), permissions);
        }
        return menu;
    }

    @Test
    @DisplayName("T38: điều kiện hiện menu của từng màn hình trong MainFrame bằng đúng quyền mà service của màn hình đòi hỏi (không ẩn thừa, không hiện thừa)")
    void menu_conditions_match_the_services_each_screen_uses() throws IOException {
        Assumptions.assumeTrue(Files.isRegularFile(MAIN_FRAME), "không thấy mã nguồn Frontend (chạy riêng Backend)");
        Map<String, Set<Permission>> menu = parseMenuConditions(Files.readString(MAIN_FRAME));
        assertEquals(SCREEN_LOADS.keySet(), menu.keySet(), "màn hình trong menu khác danh sách đã rà");
        List<String> mismatches = new ArrayList<>();
        for (Map.Entry<String, List<String>> screen : SCREEN_LOADS.entrySet()) {
            Set<Permission> needed = EnumSet.noneOf(Permission.class);
            for (String load : screen.getValue()) {
                assertTrue(REQUIRED.containsKey(load), "hàm tải của màn hình không có trong bảng quyền: " + load);
                needed.addAll(REQUIRED.get(load));
            }
            if (!needed.equals(menu.get(screen.getKey()))) {
                mismatches.add(screen.getKey() + ": menu " + menu.get(screen.getKey()) + " nhưng service cần " + needed);
            }
        }
        assertTrue(mismatches.isEmpty(), "menu lệch quyền của service: " + mismatches);

        // Với hai vai trò hiện có: màn hình hiện <=> mọi hàm tải của nó được phép.
        for (Role role : Role.values()) {
            Set<Permission> held = PermissionMatrix.permissionsOf(role);
            for (Map.Entry<String, Set<Permission>> entry : menu.entrySet()) {
                boolean visible = held.containsAll(entry.getValue());
                boolean usable = SCREEN_LOADS.get(entry.getKey()).stream().allMatch(load -> held.containsAll(REQUIRED.get(load)));
                assertEquals(usable, visible, "vai trò " + role + ", màn hình " + entry.getKey());
            }
        }
    }

    @Test
    @DisplayName("T38: menu Hệ thống: Quản lý tài khoản cần ACCOUNT_MANAGE; Sao lưu và Khôi phục cần BACKUP_RESTORE; Đổi mật khẩu, Đăng xuất, Thoát luôn hiện")
    void system_menu_conditions() throws IOException {
        Assumptions.assumeTrue(Files.isRegularFile(MAIN_FRAME), "không thấy mã nguồn Frontend (chạy riêng Backend)");
        String source = Files.readString(MAIN_FRAME);
        assertTrue(Pattern.compile("can\\(Permission\\.ACCOUNT_MANAGE\\)\\)\\s*\\{\\s*JMenuItem accounts = new JMenuItem\\(\"Quản lý tài khoản").matcher(source).find());
        assertTrue(Pattern.compile("can\\(Permission\\.BACKUP_RESTORE\\)\\)\\s*\\{\\s*JMenuItem backup = new JMenuItem\\(\"Sao lưu").matcher(source).find());
        assertTrue(Pattern.compile("can\\(Permission\\.BACKUP_RESTORE\\)\\)\\s*\\{\\s*JMenuItem restore = new JMenuItem\\(\"Khôi phục").matcher(source).find());
        assertEquals(Set.of(Permission.ACCOUNT_MANAGE), REQUIRED.get("accounts.listDetailed()"));
        assertEquals(Set.of(Permission.BACKUP_RESTORE), REQUIRED.get("backups.backup(Path)"));
    }

    @Test
    @DisplayName("T38: quyền gắn với nút / ô nhập trong từng màn hình giao diện đúng danh sách đã rà (thêm một điều kiện quyền mới mà chưa rà sẽ làm test này đỏ)")
    void ui_button_permissions_are_the_audited_ones() throws IOException {
        Path ui = MAIN_FRAME.getParent();
        Assumptions.assumeTrue(Files.isDirectory(ui), "không thấy mã nguồn Frontend (chạy riêng Backend)");
        Map<String, Set<Permission>> expected = new TreeMap<>(Map.ofEntries(
                Map.entry("HouseholdPanel.java", EnumSet.of(Permission.HOUSEHOLD_EDIT)),
                Map.entry("FeePanel.java", EnumSet.of(Permission.FEE_EDIT)),
                Map.entry("ReceivablePanel.java", EnumSet.of(Permission.FEE_EDIT)),
                Map.entry("PaymentPanel.java", EnumSet.of(Permission.PAYMENT_RECORD)),
                Map.entry("PaymentHistoryPanel.java", EnumSet.of(Permission.PAYMENT_RECORD)),
                Map.entry("ResidentTablePanel.java", EnumSet.of(Permission.RESIDENT_EDIT, Permission.MOVEMENT_RECORD, Permission.TEMP_PERIOD_RECORD, Permission.ID_VIEW_FULL)),
                Map.entry("ResidentSearchPanel.java", EnumSet.of(Permission.HOUSEHOLD_VIEW)),
                Map.entry("ResidentFormDialog.java", EnumSet.of(Permission.ID_VIEW_FULL)),
                Map.entry("FeeEditDialog.java", EnumSet.of(Permission.PRICE_EDIT)),
                Map.entry("HouseholdSearchPanel.java", EnumSet.of(Permission.FEE_VIEW))));
        Map<String, Set<Permission>> actual = new TreeMap<>();
        try (var files = Files.list(ui)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java") && !p.getFileName().toString().equals("MainFrame.java")).toList()) {
                Matcher m = Pattern.compile("\\.can\\(Permission\\.(\\w+)\\)").matcher(Files.readString(file));
                Set<Permission> used = EnumSet.noneOf(Permission.class);
                while (m.find()) {
                    used.add(Permission.valueOf(m.group(1)));
                }
                if (!used.isEmpty()) {
                    actual.put(file.getFileName().toString(), used);
                }
            }
        }
        assertEquals(expected, actual);
    }
    // <<< [S3-T38] kết thúc
}
