package campus;

import campus.view.MainView;

/**
 * V4.0 启动类。
 * <p>
 * 之前这里负责装配 DAO、Service 与视图；改成 MVC 之后，启动只做一件事：
 * 打开主视图。视图自己向控制器要能力，控制器再向单例业务对象要能力。
 * <p>
 * 依赖方向固定为 view → controller → service → dao，启动类不再参与装配。
 */
public class SystemMain {

    private SystemMain() {
        // 启动类不允许实例化
    }

    public static void main(String[] args) {
        new MainView().start();
    }
}
