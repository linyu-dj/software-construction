package campus.service;

import campus.common.Result;
import campus.entity.User;
import campus.exception.BusinessException;
import campus.exception.UserNotFoundException;
import campus.exception.WrongPasswordException;
import campus.dao.DaoFactory;
import campus.dao.UserDao;
import campus.utils.FileUtil;
import campus.utils.TimeUtil;
import campus.utils.Validator;

import campus.common.Roles;

/**
 * 用户业务类（V2.1）。
 * 从 SystemMain 搬到这里的理由：注册和登录是业务，不是界面动作。
 * 搬走之后主类只剩下「读输入 → 调方法 → 打印 Result」。
 * 返回值约定：全部返回 Result，不再出现 boolean、User 或 null。
 * 业务规则失败在方法内部捕获并转成 Result.fail，界面层不用再关心异常类型；
 * IO 这类系统故障仍然向上抛，由入口统一提示。
 */
public class UserService {

    /** 默认口令，仅用于初始化两个内置账号 */
    private static final String DEFAULT_PASSWORD = "123456";
    /** 内置账号的注册时间，固定下来方便演示时对照 */
    private static final String DEFAULT_REGISTER_TIME = "2026-11-13 00:00:00";

    /** 饿汉式单例：类加载时创建唯一业务入口 */
    private static final UserService INSTANCE = new UserService();

    private final UserDao userDao;

    /** 私有构造：DAO 由简单工厂发放，外部不再 new 业务对象 */
    private UserService() {
        this.userDao = DaoFactory.getUserDao();
    }

    /** 全局唯一入口 */
    public static UserService getInstance() {
        return INSTANCE;
    }

    /**
     * 启动加载：确保数据文件存在 → 读入内存 → 空文件时写入两个内置账号。
     * <p>
     * 返回的 msg 是交给界面层打印的提示文字；业务层自身不调用 System.out。
     */
    public Result<Integer> initialize() {
        StringBuilder notice = new StringBuilder();
        if (userDao.ensureFile()) {
            notice.append("未找到用户数据文件，已自动创建 ").append(FileUtil.USER_FILE).append("。");
        }
        userDao.load();
        if (userDao.isEmpty()) {
            userDao.add(new User(Roles.ADMIN, DEFAULT_PASSWORD, Roles.ADMIN, DEFAULT_REGISTER_TIME));
            userDao.add(new User(Roles.STUDENT, DEFAULT_PASSWORD, Roles.STUDENT, DEFAULT_REGISTER_TIME));
            userDao.saveAll(userDao.snapshot());
            notice.append("用户数据文件为空，已写入 ").append(userDao.size()).append(" 个初始化账号。");
        } else {
            notice.append("已从 ").append(FileUtil.USER_FILE).append(" 加载 ")
                    .append(userDao.size()).append(" 个用户。");
        }
        return Result.success(notice.toString(), userDao.size());
    }

    /** 注册：校验 → 组装 → 进内存 → 追加落盘 */
    public Result<User> register(String username, String password) {
        try {
            Validator.requireValidUsername(userDao, username, true);
            Validator.requireValidPassword(password, true);

            User user = new User(username, password, Roles.STUDENT, TimeUtil.now());
            userDao.add(user);
            userDao.append(user);
            return Result.success("注册成功，账号 " + username + " 已创建并保存到 " + FileUtil.USER_FILE + "。", user);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /** 登录：校验非空 → 查账号 → 比密码 */
    public Result<User> login(String username, String password) {
        try {
            Validator.requireValidUsername(userDao, username, false);
            Validator.requireValidPassword(password, false);

            User user = userDao.findByUsername(username);
            if (user == null) {
                throw new UserNotFoundException("账号 " + username + " 尚未注册，请先注册。");
            }
            if (!user.getPassword().equals(password)) {
                throw new WrongPasswordException("密码错误，请重新输入。");
            }
            return Result.success("登录成功，欢迎您 " + username + "。", user);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /** 按账号查询单个用户 */
    public Result<User> findByUsername(String username) {
        try {
            Validator.requireValidUsername(userDao, username, false);
            User user = userDao.findByUsername(username);
            if (user == null) {
                throw new UserNotFoundException("账号 " + username + " 尚未注册。");
            }
            return Result.success("查询成功。", user);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }
}
