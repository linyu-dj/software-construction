package campus.gui;

import campus.common.Result;
import campus.common.Roles;
import campus.controller.ControllerFactory;
import campus.controller.ReserveController;
import campus.controller.ResourceController;
import campus.controller.UserController;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.entity.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

/**
 * 图形主窗口（V6.0）。
 * <p>
 * 用 CardLayout 管两张卡：登录卡与主界面卡。业务全部走 V4.0 起的控制器，
 * 这里的职责仍然是「读输入、展示结果」，不判断权限、不判断状态。
 * <p>
 * 与控制台视图并存：控制台版本仍是满分基线，本类只是多一种视图实现，
 * 用来证明 MVC 的「视图可替换」不是一句口号。
 */
public class GuiFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final UserController userController = ControllerFactory.userController();
    private final ResourceController resourceController = ControllerFactory.resourceController();
    private final ReserveController reserveController = ControllerFactory.reserveController();

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    private final JTextField usernameField = new JTextField(14);
    private final JPasswordField passwordField = new JPasswordField(14);
    private final JLabel loginHint = new JLabel(" ");

    private final DefaultTableModel resourceModel =
            new DefaultTableModel(GuiSupport.RESOURCE_COLUMNS, 0) {
                private static final long serialVersionUID = 1L;

                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
    private final JTable resourceTable = new JTable(resourceModel);

    private final JLabel sessionLabel = new JLabel("未登录");
    private final JButton auditButton = new JButton("审核预约");

    private User currentUser;

    public GuiFrame() {
        super("校园资源预约系统 V6.0");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(920, 560);
        setLocationRelativeTo(null);
        root.add(buildLoginPanel(), "login");
        root.add(buildMainPanel(), "main");
        add(root);
        cards.show(root, "login");
    }

    // ==================== 登录卡 ====================

    private JPanel buildLoginPanel() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createEmptyBorder(40, 60, 40, 60));

        JLabel title = new JLabel("校园资源预约系统", JLabel.CENTER);
        title.setFont(new Font("微软雅黑", Font.BOLD, 22));
        wrapper.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("账号："));
        form.add(usernameField);
        form.add(new JLabel("密码："));
        form.add(passwordField);
        JButton loginButton = new JButton("登录");
        loginButton.addActionListener(event -> doLogin());
        form.add(new JLabel(""));
        form.add(loginButton);
        wrapper.add(form, BorderLayout.CENTER);

        loginHint.setForeground(new java.awt.Color(0xB0, 0x30, 0x30));
        JPanel south = new JPanel(new BorderLayout());
        south.add(loginHint, BorderLayout.NORTH);
        south.add(new JLabel("内置账号：admin / 123456，student / 123456", JLabel.CENTER),
                BorderLayout.SOUTH);
        wrapper.add(south, BorderLayout.SOUTH);
        return wrapper;
    }

    private void doLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        Result<User> result = userController.login(username, password);
        if (!result.isSuccess()) {
            loginHint.setText(result.getMsg());
            return;
        }
        currentUser = result.getData();
        loginHint.setText(" ");
        passwordField.setText("");
        sessionLabel.setText("当前用户：" + currentUser.getUsername()
                + "（" + GuiSupport.describeRole(currentUser) + "）");
        auditButton.setVisible(Roles.ADMIN.equals(currentUser.getRole()));
        cards.show(root, "main");
        refreshResources();
    }

    // ==================== 主界面卡 ====================

    private JPanel buildMainPanel() {
        JPanel main = new JPanel(new BorderLayout(8, 8));
        main.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JPanel header = new JPanel(new BorderLayout());
        sessionLabel.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        header.add(sessionLabel, BorderLayout.WEST);
        JButton logoutButton = new JButton("退出登录");
        logoutButton.addActionListener(event -> {
            currentUser = null;
            resourceModel.setRowCount(0);
            cards.show(root, "login");
        });
        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JButton refreshButton = new JButton("刷新资源");
        refreshButton.addActionListener(event -> refreshResources());
        headerRight.add(refreshButton);
        headerRight.add(logoutButton);
        header.add(headerRight, BorderLayout.EAST);
        main.add(header, BorderLayout.NORTH);

        main.add(new JScrollPane(resourceTable), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 6));
        JButton submitButton = new JButton("提交预约");
        submitButton.addActionListener(event -> submitReserve());
        JButton cancelButton = new JButton("取消预约");
        cancelButton.addActionListener(event -> cancelReserve());
        JButton mineButton = new JButton("我的预约");
        mineButton.addActionListener(event -> showMyReserves());
        auditButton.setVisible(false);
        auditButton.addActionListener(event -> auditReserve());
        actions.add(submitButton);
        actions.add(cancelButton);
        actions.add(mineButton);
        actions.add(auditButton);
        main.add(actions, BorderLayout.SOUTH);
        return main;
    }

    private void refreshResources() {
        if (currentUser == null) {
            return;
        }
        Result<List<CampusResource>> result = resourceController.listFor(currentUser);
        if (!result.isSuccess()) {
            JOptionPane.showMessageDialog(this, result.getMsg(), "查询失败", JOptionPane.WARNING_MESSAGE);
            return;
        }
        fillTable(GuiSupport.resourceRows(result.getData()));
    }

    private void fillTable(Object[][] rows) {
        resourceModel.setRowCount(0);
        for (Object[] row : rows) {
            resourceModel.addRow(row);
        }
    }

    private void submitReserve() {
        if (requireLogin()) {
            return;
        }
        String resourceId = prompt("资源编号（如 R001）：", selectedResourceId());
        if (resourceId == null) {
            return;
        }
        String start = prompt("开始时间（yyyy-MM-dd HH:mm）：", "");
        if (start == null) {
            return;
        }
        String end = prompt("结束时间（yyyy-MM-dd HH:mm）：", "");
        if (end == null) {
            return;
        }
        String remark = prompt("备注（可留空）：", "");
        Result<ReserveRecord> result = reserveController.submit(currentUser, resourceId, start, end,
                remark == null ? "" : remark);
        showResult(result.getMsg(), result.isSuccess());
    }

    private void cancelReserve() {
        if (requireLogin()) {
            return;
        }
        String recordId = prompt("要取消的预约编号（如 B001）：", "");
        if (recordId == null) {
            return;
        }
        Result<Void> result = reserveController.cancel(currentUser, recordId);
        showResult(result.getMsg(), result.isSuccess());
    }

    private void showMyReserves() {
        if (requireLogin()) {
            return;
        }
        Result<List<ReserveRecord>> result = reserveController.listMine(currentUser);
        if (!result.isSuccess()) {
            showResult(result.getMsg(), false);
            return;
        }
        JTable table = new JTable(GuiSupport.reserveRows(result.getData()), GuiSupport.RESERVE_COLUMNS);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new java.awt.Dimension(760, 240));
        JOptionPane.showMessageDialog(this, scroll, "我的预约", JOptionPane.PLAIN_MESSAGE);
    }

    private void auditReserve() {
        if (requireLogin()) {
            return;
        }
        String recordId = prompt("待审核预约编号（如 B001）：", "");
        if (recordId == null) {
            return;
        }
        int choice = JOptionPane.showOptionDialog(this, "请选择审核结论", "审核预约",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                new Object[]{"通过", "驳回", "取消"}, "通过");
        if (choice == 2 || choice == JOptionPane.CLOSED_OPTION) {
            return;
        }
        boolean approve = choice == 0;
        String reason = "";
        if (!approve) {
            reason = prompt("驳回原因（必填）：", "");
            if (reason == null) {
                return;
            }
        }
        Result<Void> result = reserveController.audit(currentUser, recordId, approve, reason);
        showResult(result.getMsg(), result.isSuccess());
        refreshResources();
    }

    private boolean requireLogin() {
        if (currentUser == null) {
            JOptionPane.showMessageDialog(this, "请先登录。", "提示", JOptionPane.WARNING_MESSAGE);
            return true;
        }
        return false;
    }

    private String selectedResourceId() {
        int row = resourceTable.getSelectedRow();
        return row < 0 ? "" : String.valueOf(resourceModel.getValueAt(row, 0));
    }

    private String prompt(String message, String initial) {
        Object value = JOptionPane.showInputDialog(this, message, initial);
        if (value == null) {
            return null;
        }
        return String.valueOf(value).trim();
    }

    private void showResult(String message, boolean success) {
        JOptionPane.showMessageDialog(this, message,
                success ? "操作成功" : "操作未完成",
                success ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
    }
}
