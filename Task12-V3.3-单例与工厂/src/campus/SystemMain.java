package campus;

import campus.service.ReserveRecordService;
import campus.service.ResourceService;
import campus.service.UserService;
import campus.ui.console.ConsoleView;

/**
 * V3.3 启动类。
 * <p>
 * V3.1 在这里装配 DAO 并注入 Service；V3.3 之后不再需要手工装配：
 * 三个业务对象都是饿汉单例，DAO 由 DaoFactory 统一发放，
 * 所以启动类只做一件事——拿到三个唯一入口，交给视图，开始跑。
 * <p>
 * 这样做的直接好处是「谁来装配」这个问题消失：无论从哪个入口取用，
 * 拿到的都是同一份内存数据，不会出现两个 Service 各持一个 DAO 的情况。
 */
public class SystemMain {

    private SystemMain() {
        // 启动类不允许实例化
    }

    public static void main(String[] args) {
        ConsoleView console = new ConsoleView(UserService.getInstance(),
                ResourceService.getInstance(),
                ReserveRecordService.getInstance());
        console.start();
    }
}
