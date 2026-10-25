package vn.bluemoon.ui;

import java.awt.Color;
import java.awt.FlowLayout;
import java.util.Arrays;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.WindowConstants;

import vn.bluemoon.app.AppContext;
import vn.bluemoon.service.LoginFailedException;

/**
 * [S1-T09] Màn hình đăng nhập với nhãn tiếng Việt.
 * [S1-T10] Lỗi đăng nhập chỉ hiển thị MỘT thông báo chung (AC-US01-02); thành công thì mở cửa sổ chính (AC-US01-01).
 */
final class LoginFrame extends JFrame {

    // >>> [S1-T09] bắt đầu: bố cục màn hình đăng nhập
    private final AppContext context;
    private final Runnable onSuccess;
    private final JTextField username = new JTextField(20);
    private final JPasswordField password = new JPasswordField(20);
    private final JLabel message = new JLabel(" ");

    LoginFrame(AppContext context, Runnable onSuccess) {
        super("BlueMoon - Đăng nhập");
        this.context = context;
        this.onSuccess = onSuccess;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        FormPanel form = new FormPanel();
        form.addField("username", "Tên đăng nhập", username);
        form.addField("password", "Mật khẩu", password);

        message.setForeground(new Color(0xB00020));
        JButton loginButton = new JButton("Đăng nhập");
        loginButton.addActionListener(e -> doLogin());
        getRootPane().setDefaultButton(loginButton);

        javax.swing.JPanel south = new javax.swing.JPanel(new java.awt.BorderLayout());
        south.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 12, 12, 12));
        south.add(message, java.awt.BorderLayout.CENTER);
        javax.swing.JPanel buttons = new javax.swing.JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttons.add(loginButton);
        south.add(buttons, java.awt.BorderLayout.EAST);

        getContentPane().add(new JLabel("  Phần mềm quản lý chung cư BlueMoon", JLabel.LEFT), java.awt.BorderLayout.NORTH);
        getContentPane().add(form, java.awt.BorderLayout.CENTER);
        getContentPane().add(south, java.awt.BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(null);
    }
    // <<< [S1-T09] kết thúc

    // >>> [S1-T10] bắt đầu: xử lý đăng nhập: một thông báo lỗi chung, thành công thì mở cửa sổ chính
    private void doLogin() {
        char[] chars = password.getPassword();
        try {
            context.auth.login(username.getText(), new String(chars));
            message.setText(" ");
            password.setText("");
            onSuccess.run();
        } catch (LoginFailedException e) {
            message.setText(e.getMessage());
            password.setText("");
        } catch (RuntimeException e) {
            message.setText("<html>" + Ui.html(Ui.describe(e)) + "</html>");
        } finally {
            Arrays.fill(chars, '\0');
        }
    }
    // <<< [S1-T10] kết thúc
}
