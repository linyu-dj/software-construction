package campus;

import campus.view.MainView;

/**
 * V4.0 启动类。
 * <p>
 * MVC 分层之后，装配责任上移到控制器：三个业务入口由各自控制器单例持有，
 * 视图通过控制器单例拿业务结果，启动类不再手工装配 Service，
 * 也不向视图传递任何业务对象，只做一件事——创建主视图并启动游客流程。
 */
public class SystemMain {

    private SystemMain() {
        // 启动类不允许实例化
    }

    public static void main(String[] args) {
        new MainView().start();
    }
}
