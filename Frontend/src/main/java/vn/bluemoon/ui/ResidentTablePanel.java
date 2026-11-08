package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Movement;
import vn.bluemoon.model.Resident;
import vn.bluemoon.service.InputParsers;
import vn.bluemoon.service.Permission;
import vn.bluemoon.service.PeriodView;
import vn.bluemoon.service.ResidentRow;
import vn.bluemoon.service.Session;

/**
 * Bảng nhân khẩu dùng chung cho chi tiết hộ và màn hình Nhân khẩu.
 * [S1-T27] Hiển thị danh sách nhân khẩu với trạng thái; danh sách rỗng hiện thông báo thay vì lỗi (AC-US07-02).
 * [S1-T43] Cột tạm trú / tạm vắng đánh dấu "Đã hết hạn" bằng chữ đỏ (AC-US14-03).
 * [S1-T48] Nút chức năng chỉ hiện khi vai trò có quyền (AC-US05); việc chặn thật nằm ở service.
 */
final class ResidentTablePanel extends JPanel implements Reloadable {

    // >>> [S1-T27] bắt đầu: bảng nhân khẩu: cột, dòng trống hiện thông báo
    private final AppContext context;
    private final Supplier<List<ResidentRow>> loader;
    private final Long householdId;
    private final DefaultTableModel model;
    private final JTable table;
    private final JLabel emptyLabel = new JLabel("Chưa có nhân khẩu nào.");
    private List<ResidentRow> rows = List.of();

    /** @param householdId mã hộ nếu là chi tiết hộ (cho phép thêm người); null nếu là danh sách toàn bộ */
    ResidentTablePanel(AppContext context, Supplier<List<ResidentRow>> loader, Long householdId) {
        super(new BorderLayout());
        this.context = context;
        this.loader = loader;
        this.householdId = householdId;

        String[] columns = {"Căn hộ", "Họ tên", "Ngày sinh", "Giới tính", "Quan hệ với chủ hộ", "Trạng thái", "Tạm trú / tạm vắng"};
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getColumnModel().getColumn(6).setCellRenderer(new ExpiredRenderer());  // [S1-T43] cột tạm trú / tạm vắng dùng bộ tô đỏ
        if (householdId != null) {
            // Trong chi tiết hộ cột "Căn hộ" thừa; chỉ ẩn MỘT lần ở đây, không ẩn trong reload().
            table.removeColumn(table.getColumnModel().getColumn(0));
        }
        add(new JScrollPane(table), BorderLayout.CENTER);

        emptyLabel.setHorizontalAlignment(JLabel.CENTER);
        add(emptyLabel, BorderLayout.NORTH);
        add(buttons(), BorderLayout.SOUTH);
        reload();
    }
    // <<< [S1-T27] kết thúc


    // >>> [S1-T28] bắt đầu: tải lại danh sách từ service
    /** [S1-T28] Tải lại danh sách từ service. */
    @Override
    public void reload() {
        try {
            rows = loader.get();
        } catch (RuntimeException e) {
            rows = List.of();
            Ui.showError(this, e);
        }
        model.setRowCount(0);
        for (ResidentRow row : rows) {
            Resident r = row.view().resident();
            model.addRow(new Object[] {
                    row.apartmentNumber(),
                    r.fullName(),
                    InputParsers.format(r.dateOfBirth()),
                    r.gender().toString(),
                    r.relationToOwner(),
                    row.view().status().toString(),
                    periodText(row.view().periods())});
        }
        emptyLabel.setVisible(rows.isEmpty());
    }
    // <<< [S1-T28] kết thúc

    // >>> [S1-T43] bắt đầu: chữ mô tả đợt tạm trú / tạm vắng kèm trạng thái
    private static String periodText(List<PeriodView> periods) {
        List<String> parts = new ArrayList<>();
        for (PeriodView p : periods) {
            parts.add(p.period().type() + " " + InputParsers.format(p.period().startDate()) + "-"
                    + InputParsers.format(p.period().endDate()) + " (" + p.status() + ")");
        }
        return String.join("; ", parts);
    }
    // <<< [S1-T43] kết thúc


    // >>> [S1-T43] bắt đầu: tô đỏ ô tạm trú / tạm vắng đã hết hạn
    /** [S1-T43] Tô đỏ ô có đợt tạm trú / tạm vắng đã hết hạn. */
    private static final class ExpiredRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int column) {
            Component c = super.getTableCellRendererComponent(t, value, selected, focus, row, column);
            boolean expired = value != null && value.toString().contains("Đã hết hạn");
            c.setForeground(expired && !selected ? new Color(0xB00020) : t.getForeground());
            return c;
        }
    }
    // <<< [S1-T43] kết thúc
}
