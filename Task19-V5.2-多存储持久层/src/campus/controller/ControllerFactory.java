package campus.controller;

import campus.controller.impl.ReserveControllerImpl;
import campus.controller.impl.ResourceControllerImpl;
import campus.controller.impl.UserControllerImpl;
import campus.log.OperationLogProxy;

/**
 * 控制器工厂（V4.2）。
 * <p>
 * 视图唯一允许取控制器的入口。它做两件事：
 * 先取实现类的单例，再用日志代理包一层，最后把代理对象交出去。
 * <p>
 * 为什么工厂里用 static final 缓存代理：代理本身无状态，每次 new 都是浪费；
 * 缓存一次也保证了「同一个控制器在整个进程里只有一个代理对象」，和 V3.3 的单例口径一致。
 */
public final class ControllerFactory {

    private static final UserController USER_CONTROLLER =
            OperationLogProxy.wrap(UserController.class, UserControllerImpl.getInstance());

    private static final ResourceController RESOURCE_CONTROLLER =
            OperationLogProxy.wrap(ResourceController.class, ResourceControllerImpl.getInstance());

    private static final ReserveController RESERVE_CONTROLLER =
            OperationLogProxy.wrap(ReserveController.class, ReserveControllerImpl.getInstance());

    private ControllerFactory() {
        // 工厂类不允许实例化
    }

    public static UserController userController() {
        return USER_CONTROLLER;
    }

    public static ResourceController resourceController() {
        return RESOURCE_CONTROLLER;
    }

    public static ReserveController reserveController() {
        return RESERVE_CONTROLLER;
    }
}
