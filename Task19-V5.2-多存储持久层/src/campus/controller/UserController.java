package campus.controller;

import campus.annotation.OperationLog;
import campus.common.Result;
import campus.entity.User;

/**
 * 用户控制器接口（V4.2）。
 * <p>
 * 控制器从类改成接口，是 V4.2 的关键一步：JDK 动态代理只能代理接口，
 * 代理对象拿到的 Method 也来自接口，所以注解必须写在这里。
 * 实现类在 controller.impl 包里，视图只认这个接口，不认实现。
 */
public interface UserController {

    /** 启动加载：建文件、读数据、空文件时写内置账号。启动动作不记日志，避免每次运行都刷三条 */
    Result<Integer> initialize();

    /** 登录：参数里没有 User，用 operatorArg = 0 把第一个参数当操作人账号 */
    @OperationLog(value = "用户登录", operatorArg = 0)
    Result<User> login(String username, String password);

    @OperationLog(value = "用户注册", operatorArg = 0)
    Result<User> register(String username, String password);

    Result<User> findByUsername(String username);
}
