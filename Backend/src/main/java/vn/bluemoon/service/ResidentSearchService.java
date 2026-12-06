package vn.bluemoon.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.bluemoon.dao.HouseholdDao;
import vn.bluemoon.dao.MovementDao;
import vn.bluemoon.dao.ResidentDao;
import vn.bluemoon.dao.TemporaryPeriodDao;
import vn.bluemoon.db.Database;
import vn.bluemoon.model.Household;
import vn.bluemoon.model.Resident;

/**
 * Tìm nhân khẩu trong tất cả các hộ (US-28).
 * [S3-T19] {@link #search}: theo toàn bộ hoặc một phần họ tên và thông tin cơ bản (ngày sinh, số căn hộ), không phân biệt hoa thường và dấu (dùng {@link SearchText});
 * mỗi kết quả kèm hộ gia đình của nhân khẩu (AC-US28-01); {@link #noResultMessage} (AC-US28-02).
 * Quyền: RESIDENT_VIEW, kiểm tra ở tầng service (xem docs/Ma_Tran_Vai_Tro_S3.md).
 */
public final class ResidentSearchService {

    // >>> [S3-T19] bắt đầu: thành phần phụ thuộc và kiểm tra quyền
    private final Database db;
    private final ResidentDao residents;
    private final HouseholdDao households;
    private final ResidentViewBuilder views;
    private final SessionContext context;
    private final Clock clock;

    public ResidentSearchService(Database db, ResidentDao residents, HouseholdDao households, MovementDao movements,
                                 TemporaryPeriodDao periods, SessionContext context, Clock clock) {
        this.db = db;
        this.residents = residents;
        this.households = households;
        this.views = new ResidentViewBuilder(residents, movements, periods);
        this.context = context;
        this.clock = clock;
    }
    // <<< [S3-T19] kết thúc

    // >>> [S3-T19] bắt đầu: số giấy tờ HIỂN THỊ của một nhân khẩu trong kết quả tìm kiếm: MỘT chỗ duy nhất để đổi cách hiển thị
    /**
     * Chữ hiển thị của số giấy tờ trong kết quả tìm kiếm; rỗng nếu nhân khẩu chưa có số. Rà soát S3-T41 (O-6): việc che số đã làm ở {@link ResidentViewBuilder}
     * (S3-T26: mọi {@code ResidentView} chỉ mang bản che, xem {@link IdNumberMask}), nên số nhận ở đây LUÔN là bản che; hàm này không che thêm. Số đầy đủ chỉ lấy được qua
     * {@link ResidentService#get} cho vai trò có ID_VIEW_FULL (S3-T27). Mọi màn hình tìm kiếm lấy chữ từ {@link ResidentSearchRow#idNumberText()}.
     */
    private String idNumberText(Resident resident) {
        return resident.idNumber() == null ? "" : resident.idNumber();
    }
    // <<< [S3-T19] kết thúc

    // >>> [S3-T19] bắt đầu: tìm nhân khẩu theo họ tên và thông tin cơ bản, kết quả kèm hộ gia đình (AC-US28-01, AC-US28-02)
    /** Nhân khẩu xếp theo họ tên (không dấu), cùng tên thì theo số căn hộ tự nhiên rồi mã nhân khẩu. */
    private static final Comparator<ResidentSearchRow> BY_NAME = Comparator
            .comparing((ResidentSearchRow r) -> SearchText.fold(r.fullName()))
            .thenComparing((a, b) -> HouseholdSearchService.naturalCompare(a.apartmentNumber(), b.apartmentNumber()))
            .thenComparingLong(ResidentSearchRow::residentId);

    /**
     * AC-US28-01: mọi nhân khẩu (kể cả người đã rời đi, vì vẫn nằm trong lịch sử) có HỌ TÊN chứa từ khóa (toàn bộ hoặc một phần), hoặc có ngày sinh (dạng dd/MM/yyyy) hay số căn hộ
     * của hộ chứa từ khóa; không phân biệt hoa thường và dấu tiếng Việt ("nguyen" khớp "Nguyễn", "dang" khớp "Đặng"). Số căn hộ còn khớp khi bỏ dấu gạch và khoảng trắng.
     * Mỗi kết quả kèm số căn hộ và tên chủ hộ của hộ chứa người đó, trạng thái cư trú hôm nay. KHÔNG tìm theo số giấy tờ (xem docs/Luu_Y_Cho_PO_S3.md).
     * Từ khóa rỗng (hoặc chỉ có khoảng trắng) trả về mọi nhân khẩu. AC-US28-02: không ai khớp thì trả về danh sách rỗng; giao diện hiển thị {@link #noResultMessage}.
     * Ký tự % và _ là chữ thường. Kết quả theo họ tên.
     */
    public List<ResidentSearchRow> search(String query) {
        context.require(Permission.RESIDENT_VIEW);
        String folded = SearchText.fold(query);
        String compact = SearchText.compact(folded);
        LocalDate today = LocalDate.now(clock);
        return db.read(c -> {
            Map<Long, Household> byId = new HashMap<>();
            for (Household h : households.search(c, "")) {
                byId.put(h.id(), h);
            }
            return find(c, byId, folded, compact, today);
        });
    }

    private List<ResidentSearchRow> find(Connection c, Map<Long, Household> byId, String folded, String compact, LocalDate today)
            throws SQLException {
        List<ResidentSearchRow> result = new ArrayList<>();
        for (ResidentView view : views.forAll(c, today)) {
            Resident r = view.resident();
            Household household = byId.get(r.householdId());
            if (household == null || !matches(r, household, folded, compact)) {
                continue;
            }
            result.add(new ResidentSearchRow(r.id(), r.fullName(), r.dateOfBirth(), r.gender(), r.relationToOwner(), idNumberText(r),
                    view.status(), household.id(), household.apartmentNumber(), household.ownerName()));
        }
        result.sort(BY_NAME);
        return result;
    }

    private static boolean matches(Resident resident, Household household, String folded, String compact) {
        if (folded.isEmpty() || SearchText.fold(resident.fullName()).contains(folded)) {
            return true;
        }
        if (resident.dateOfBirth() != null && InputParsers.format(resident.dateOfBirth()).contains(folded)) {
            return true;
        }
        String apartment = SearchText.fold(household.apartmentNumber());
        return apartment.contains(folded) || (!compact.isEmpty() && SearchText.compact(apartment).contains(compact));
    }

    /** AC-US28-02: thông báo khi không có nhân khẩu nào phù hợp với từ khóa. */
    public static String noResultMessage(String query) {
        String text = query == null ? "" : query.trim();
        return "Không tìm thấy nhân khẩu nào phù hợp với \"" + text
                + "\". Hãy kiểm tra lại họ tên (có thể gõ không dấu), hoặc bấm \"Xem tất cả nhân khẩu\".";
    }
    // <<< [S3-T19] kết thúc
}
