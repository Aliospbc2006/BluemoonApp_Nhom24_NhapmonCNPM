package vn.bluemoon.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.model.Household;
import vn.bluemoon.service.HouseholdSearchRow;
import vn.bluemoon.service.HouseholdSearchService;
import vn.bluemoon.service.Money;
import vn.bluemoon.service.Permission;

/**
 * [S3-T01] Màn hình Tìm kiếm hộ gia đình (US-27): mở ra là thấy tất cả hộ theo thứ tự số căn hộ (AC-US27-04).
 * [S3-T02] Ô tìm theo số căn hộ hoặc tên chủ hộ; không có kết quả thì hiện thông báo (AC-US27-03).
 * [S3-T03] Cột tổng số tiền còn nợ trong từng dòng (AC-US27-01).
 * Chỉ hiện với vai trò có quyền HOUSEHOLD_VIEW; việc chặn thật nằm ở HouseholdSearchService.
 */
final class HouseholdSearchPanel extends JPanel implements Reloadable {

    // >>> [S3-T01] bắt đầu: màn hình Tìm kiếm hộ: bảng kết quả, chế độ xem tất cả hộ, nút Chi tiết
    private static final String EMPTY_LIST_MESSAGE = "Chưa có hộ gia đình nào.";

    private final AppContext context;
    private final JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
    private final JButton showAllButton = new JButton("Xem tất cả hộ");
    private final JLabel message = new JLabel(" ");
    private final DefaultTableModel model;
    private final JTable table;
    private List<HouseholdSearchRow> rows = List.of();
    private Supplier<List<HouseholdSearchRow>> source;
    private String emptyMessage = EMPTY_LIST_MESSAGE;
    // <<< [S3-T01] kết thúc
    // >>> [S3-T02] bắt đầu: ô nhập từ khóa tìm theo số căn hộ hoặc tên chủ hộ
    private final JTextField searchField = new JTextField(24);
    // <<< [S3-T02] kết thúc

    // >>> [S3-T01] bắt đầu: dựng bảng kết quả và nút của màn hình
    HouseholdSearchPanel(AppContext context) {
        super(new BorderLayout());
        this.context = context;
        this.source = context.householdSearch::listAll;

        model = new DefaultTableModel(new String[] {"Số căn hộ", "Chủ hộ", "Diện tích (m²)", "Liên hệ"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        // <<< [S3-T01] kết thúc
        // >>> [S3-T03] bắt đầu: cột tổng số tiền còn nợ (căn phải)
        model.addColumn("Tổng còn nợ");
        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(4).setCellRenderer(right);
        // <<< [S3-T03] kết thúc
        // >>> [S3-T02] bắt đầu: ô tìm kiếm và nút Tìm đặt trước nút Xem tất cả hộ
        top.add(new JLabel("Tìm theo số căn hộ / tên chủ hộ:"));
        top.add(searchField);
        JButton searchButton = new JButton("Tìm");
        searchButton.addActionListener(e -> runSearch());
        searchField.addActionListener(e -> runSearch());
        top.add(searchButton);
        showAllButton.addActionListener(e -> searchField.setText(""));
        // <<< [S3-T02] kết thúc
        // >>> [S3-T01] bắt đầu: nút Xem tất cả hộ, Chi tiết, Tải lại và bố cục
        showAllButton.addActionListener(e -> showAll());
        top.add(showAllButton);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(button("Chi tiết", this::showDetail));
        // <<< [S3-T01] kết thúc
        // >>> [S3-T06] bắt đầu: nút mở khoản thu và lịch sử thanh toán của hộ đang chọn (US-29)
        if (context.session.requireLogin().can(Permission.FEE_VIEW)) {  // Rà soát S3-T38: HouseholdFeeOverviewService cần cả HOUSEHOLD_VIEW và FEE_VIEW
            bottom.add(button("Khoản thu và thanh toán", this::showFees));
        }
        // <<< [S3-T06] kết thúc
        // >>> [S3-T01] bắt đầu: nút Tải lại và dòng thông báo
        bottom.add(button("Tải lại", this::reload));
        bottom.add(message);
        add(bottom, BorderLayout.SOUTH);
    }

    private static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(e -> action.run());
        return button;
    }

    /** Chế độ xem tất cả hộ theo thứ tự số căn hộ (AC-US27-04). */
    private void showAll() {
        source = context.householdSearch::listAll;
        emptyMessage = EMPTY_LIST_MESSAGE;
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
        for (HouseholdSearchRow row : rows) {
            Household h = row.household();
            List<Object> cells = new ArrayList<>(List.of(h.apartmentNumber(), h.ownerName(),
                    h.areaM2() == null ? "" : Money.formatNumber(h.areaM2()), h.contact()));
            // <<< [S3-T01] kết thúc
            // >>> [S3-T03] bắt đầu: ô tổng số tiền còn nợ của dòng, dùng Money.format
            cells.add(Money.format(row.totalOutstanding()));
            // <<< [S3-T03] kết thúc
            // >>> [S3-T01] bắt đầu: thêm dòng vào bảng và dòng thông báo bên dưới
            model.addRow(cells.toArray());
        }
        message.setText(rows.isEmpty() ? emptyMessage : "Có " + rows.size() + " hộ.");
    }

    private void showDetail() {
        int index = table.getSelectedRow();
        if (index < 0) {
            Ui.showInfo(this, "Vui lòng chọn một hộ trong danh sách.");
            return;
        }
        new HouseholdDetailDialog(SwingUtilities.getWindowAncestor(this), context, rows.get(index).id()).setVisible(true);
        reload();
    }
    // <<< [S3-T01] kết thúc

    // >>> [S3-T06] bắt đầu: mở hộp thoại khoản thu (thẻ Khoản thu, thẻ Lịch sử thanh toán) của hộ đang chọn; tải lại để cột Tổng còn nợ luôn mới
    private void showFees() {
        int index = table.getSelectedRow();
        if (index < 0) {
            Ui.showInfo(this, "Vui lòng chọn một hộ trong danh sách.");
            return;
        }
        new HouseholdFeeOverviewDialog(SwingUtilities.getWindowAncestor(this), context, rows.get(index).id()).setVisible(true);
        reload();
    }
    // <<< [S3-T06] kết thúc

    // >>> [S3-T02] bắt đầu: tìm theo từ khóa; từ khóa rỗng thì quay về xem tất cả hộ; không có kết quả thì hiện thông báo
    private void runSearch() {
        String text = searchField.getText();
        if (text.isBlank()) {
            showAll();
            return;
        }
        source = () -> context.householdSearch.search(text);
        emptyMessage = HouseholdSearchService.noResultMessage(text);
        reload();
    }
    // <<< [S3-T02] kết thúc
}
