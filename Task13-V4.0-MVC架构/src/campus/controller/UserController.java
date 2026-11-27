package campus.controller;

import campus.common.Result;
import campus.entity.User;
import campus.service.UserService;


/**
 * {name} 控制器（V4.0）。
 * <p>
 * 视图与业务之间的一层薄壳：把界面动作翻译成业务方法调用，再把 Result 原样交回视图。
 * 这一层不写业务规则、不碰文件，只负责「哪个界面动作对应哪个业务方法」，
 * 将来换视图（Swing、网页）时，替换的是 view，这里是稳定的接缝。
 */
public class UserController {

    private static final UserController INSTANCE = new UserController();

    private final UserService userService;

    private UserController() {
        this.userService = UserService.getInstance();
    }

    public static UserController getInstance() {
        return INSTANCE;
    }

    /** 启动加载：建文件、读数据、空文件时写内置账号 */
    public Result<Integer> initialize() {
        return userService.initialize();
    }

    public Result<User> login(String username, String password) {
        return userService.login(username, password);
    }

    public Result<User> register(String username, String password) {
        return userService.register(username, password);
    }

    public Result<User> findByUsername(String username) {
        return userService.findByUsername(username);
    }

}
