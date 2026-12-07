package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.service.InputParsers;
import vn.bluemoon.service.Permission;
import vn.bluemoon.service.ResidentSearchRow;
import vn.bluemoon.service.ResidentSearchService;

/**
 * [S3-T20] Màn hình Tìm nhân khẩu (US-28): tìm theo toàn bộ hoặc một phần họ tên (không phân biệt hoa thường và dấu) trong tất cả các hộ; mỗi kết quả kèm số căn hộ và chủ hộ
 * của hộ đó (AC-US28-01). Không có kết quả thì hiện thông báo không tìm thấy nhân khẩu nào (AC-US28-02). Mở ra là thấy tất cả nhân khẩu.
 * Cột "Số giấy tờ" lấy chữ từ {@link ResidentSearchRow#idNumberText()}: luôn là bản che (S3-T26 làm ở ResidentViewBuilder trong service, giao diện không che thêm và không có số đầy đủ để che).
 * Menu chỉ hiện với quyền RESIDENT_VIEW; việc chặn thật nằm ở {@link ResidentSearchService}.
 */
final class ResidentSearchPanel extends JPanel implements Reloadable {

    // >>> [S3-T20] bắt đầu: ô nhập họ tên, bảng kết quả kèm hộ gia đình, thông báo không tìm thấy, nút Chi tiết hộ
    private static final String EMPTY_LIST_MESSAGE = "Chưa có nhân khẩu nào.";

    private final AppContext context;
    private final JTextField searchField = new JTextField(24);
    private final JLabel message = new JLabel(" ");
    private final DefaultTableModel model = new DefaultTableModel(new String[] {"Họ tên", "Ngày sinh", "Giới tính", "Quan hệ với chủ hộ", "Trạng thái",
        "Số giấy tờ", "Căn hộ", "Chủ hộ"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private List<ResidentSearchRow> rows = List.of();
    private Supplier<List<ResidentSearchRow>> source;
    private String emptyMessage = EMPTY_LIST_MESSAGE;

    ResidentSearchPanel(AppContext context) {
        super(new BorderLayout());
        this.context = context;
        this.source = () -> context.residentSearch.search("");

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Tìm theo họ tên:"));
        top.add(searchField);
        JButton searchButton = new JButton("Tìm");
        searchButton.addActionListener(e -> runSearch());
        searchField.addActionListener(e -> runSearch());
        top.add(searchButton);
        JButton showAll = new JButton("Xem tất cả nhân khẩu");
        showAll.addActionListener(e -> {
            searchField.setText("");
            showAll();
        });
        top.add(showAll);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (context.session.requireLogin().can(Permission.HOUSEHOLD_VIEW)) {
            JButton detail = new JButton("Chi tiết hộ");
            detail.addActionListener(e -> showHousehold());
            bottom.add(detail);
        }
        JButton refresh = new JButton("Tải lại");
        refresh.addActionListener(e -> reload());
        bottom.add(refresh);
        bottom.add(message);
        add(bottom, BorderLayout.SOUTH);
    }

    private void showAll() {
        source = () -> context.residentSearch.search("");
        emptyMessage = EMPTY_LIST_MESSAGE;
        reload();
    }

    private void runSearch() {
        String text = searchField.getText();
        if (text.isBlank()) {
            showAll();
            return;
        }
        source = () -> context.residentSearch.search(text);
        emptyMessage = ResidentSearchService.noResultMessage(text);
        reload();
    }

    @Override
    public void reload() {
        try {
            rows = source.get();
        } catch (RuntimeException e) {
            rows = List.of();
            Ui.showError(this, e);
        }
        model.setRowCount(0);
        for (ResidentSearchRow row : rows) {
            model.addRow(new Object[] {row.fullName(), InputParsers.format(row.dateOfBirth()), row.gender().toString(), row.relationToOwner(),
                row.status().toString(), row.idNumberText(), row.apartmentNumber(), row.ownerName()});
        }
        message.setText(rows.isEmpty() ? emptyMessage : "Có " + rows.size() + " nhân khẩu.");
    }

    private void showHousehold() {
        int index = table.getSelectedRow();
        if (index < 0) {
            Ui.showInfo(this, "Vui lòng chọn một nhân khẩu trong danh sách.");
            return;
        }
        long householdId = rows.get(table.convertRowIndexToModel(index)).householdId();
        new HouseholdDetailDialog(SwingUtilities.getWindowAncestor(this), context, householdId).setVisible(true);
        reload();
    }
    // <<< [S3-T20] kết thúc
}
