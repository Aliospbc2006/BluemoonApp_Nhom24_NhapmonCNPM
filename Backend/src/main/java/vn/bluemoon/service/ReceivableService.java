package vn.bluemoon.service;


import vn.bluemoon.dao.HouseholdDao;
import vn.bluemoon.dao.ReceivableDao;
import vn.bluemoon.db.Database;

/**
 * Nghiệp vụ khoản phải thu (US-19, US-20).
 * [S2-T11] Sinh số tiền = diện tích x đơn giá, làm tròn theo {@link ReceivableCalculator#DEFAULT_ROUNDING}, chụp lại diện tích và đơn giá.
 * [S2-T12] Chống trùng cùng (hộ, khoản thu, kỳ): kiểm tra trước + ràng buộc UNIQUE.
 * [S2-T13] {@link #generate}: sinh cho một khoản thu, bỏ qua và báo các hộ có diện tích không hợp lệ.
 * [S2-T15] {@link #explain}: diễn giải cách tính.
 *
 * <p>Quyền (dùng quyền có sẵn, xem docs/Ma_Tran_Vai_Tro_S2.md): sinh khoản phải thu cần FEE_EDIT (thay đổi số tiền phải thu);
 * xem danh sách và diễn giải cách tính cần FEE_VIEW (Thủ quỹ có quyền này nên giải thích được số tiền cho hộ).
 */
public final class ReceivableService {

    // >>> [S2-T10][S2-T11][S2-T12][S2-T13][S2-T15] bắt đầu: thành phần phụ thuộc và kiểm tra quyền qua SessionContext
    private final Database db;
    private final ReceivableDao receivables;
    private final HouseholdDao households;
    private final FeeService fees;
    private final SessionContext context;

    public ReceivableService(Database db, ReceivableDao receivables, HouseholdDao households, FeeService fees,
                             SessionContext context) {
        this.db = db;
        this.receivables = receivables;
        this.households = households;
        this.fees = fees;
        this.context = context;
    }
    // <<< [S2-T10][S2-T11][S2-T12][S2-T13][S2-T15] kết thúc


}
