package campus.controller;
import campus.common.Result;
import campus.entity.User;
import campus.service.UserService;

/**
 * 用户控制器（V4.0）。
 * 视图与业务之间的一层薄壳：把界面动作翻译成业务方法调用，再把 Result 原样交回视图。
 * 这一层不写业务规则、不碰文件，将来换视图时替换的是 view，这里是稳定接缝。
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
    public Result<Integer> initialize(){
        return userService.initialize();
    }
    public Result<User> login(String username, String password){
        return userService.login(username, password);
    }
    public Result<User> register(String username, String password) {
        return userService.register(username, password);
    }
    public Result<User> findByUsername(String username){
        return userService.findByUsername(username);
    }
}
