package campus.controller.impl;

import campus.common.Result;
import campus.entity.User;
import campus.service.UserService;
import campus.controller.UserController;

/**
 * 用户控制器实现（V4.2）。
 * <p>
 * 和 V4.0 的控制器内容一样：只做转发，不写业务规则。
 * 区别有两个：一是类名加了 Impl、实现 UserController 接口；
 * 二是这个类不再被视图直接取用，它只交给 ControllerFactory 包一层日志代理。
 */
public class UserControllerImpl implements UserController {

    private static final UserControllerImpl INSTANCE = new UserControllerImpl();

    private final UserService userService;

    private UserControllerImpl() {
        this.userService = UserService.getInstance();
    }

    public static UserControllerImpl getInstance() {
        return INSTANCE;
    }

    @Override
    public Result<Integer> initialize() {
        return userService.initialize();
    }

    @Override
    public Result<User> login(String username, String password) {
        return userService.login(username, password);
    }

    @Override
    public Result<User> register(String username, String password) {
        return userService.register(username, password);
    }

    @Override
    public Result<User> findByUsername(String username) {
        return userService.findByUsername(username);
    }
}
