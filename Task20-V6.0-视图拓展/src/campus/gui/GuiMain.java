package campus.gui;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * 图形界面启动类（V6.0）。
 * <p>
 * 与控制台入口并列：控制台跑 campus.SystemMain，图形界面跑 campus.gui.GuiMain。
 * Swing 组件必须在事件分发线程里创建，因此整体包在 invokeLater 里。
 */
public final class GuiMain {

    private GuiMain() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                // 取系统外观失败时退回默认外观，不影响功能
                System.err.println("[界面] 系统外观不可用，使用默认外观。");
            }
            new GuiFrame().setVisible(true);
        });
    }
}
