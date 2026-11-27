package campus;

import campus.dao.ReserveRecordDao;
import campus.dao.ResourceDao;
import campus.dao.UserDao;
import campus.service.ReserveRecordService;
import campus.service.ResourceService;
import campus.service.UserService;
import campus.ui.console.ConsoleView;

/**
 * V3.1 启动类：装配根 + 启动。
 * <p>
 * 只有这里同时认识 ui、service、dao 三个包——它负责把 DAO 组装进 Service，
 * 再把 Service 交给视图。三个层内部各自只依赖下一层，谁也不回头调用上一层。
 * <p>
 * 装配放在启动类而不是视图里，是为了让「界面不认识数据访问层」这条约束成立：
 * 视图拿到的永远是已经装配好的业务对象。
 */
public class SystemMain {

    private SystemMain() {
        // 启动类不允许实例化
    }

    public static void main(String[] args) {
        UserDao userDao = new UserDao();
        ResourceDao resourceDao = new ResourceDao();
        ReserveRecordDao reserveDao = new ReserveRecordDao();

        UserService userService = new UserService(userDao);
        ResourceService resourceService = new ResourceService(resourceDao, reserveDao);
        ReserveRecordService reserveService = new ReserveRecordService(reserveDao, resourceDao);

        new ConsoleView(userService, resourceService, reserveService).start();
    }
}
