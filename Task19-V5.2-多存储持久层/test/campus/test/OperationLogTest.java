package campus.test;

import campus.annotation.OperationLog;
import campus.common.Result;
import campus.common.Roles;
import campus.controller.ControllerFactory;
import campus.controller.ResourceController;
import campus.controller.UserController;
import campus.dao.ResourceDao;
import campus.dao.UserDao;
import campus.entity.CampusResource;
import campus.entity.User;
import campus.enums.ResourceStatus;
import campus.log.OperationLogger;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** V4.2 注解自动日志单元测试：注解可读性、代理转发、成功/失败留痕、未标注不记 */
public class OperationLogTest {

    private static User admin() {
        return new User("admin", "123456", Roles.ADMIN, "2026-11-13 00:00:00");
    }

    private static User student() {
        return new User("student", "123456", Roles.STUDENT, "2026-11-13 00:00:00");
    }

    /** 每条用例开始前清空日志文件，保证断言只看本条用例产生的记录 */
    private static void clearLog() {
        File file = new File(OperationLogger.LOG_FILE);
        if (file.exists() && !file.delete()) {
            throw new IllegalStateException("无法删除旧日志文件 " + OperationLogger.LOG_FILE);
        }
    }

    private static List<String> readLog() {
        File file = new File(OperationLogger.LOG_FILE);
        if (!file.exists()) {
            return new ArrayList<>();
        }
        try {
            return Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("读取日志失败：" + e.getMessage(), e);
        }
    }

    private static String joinLog() {
        return String.join("\n", readLog());
    }

    /** 准备两个内置账号：前序用例可能已经把用户集合清空，这里显式铺一遍 */
    private static void seedUsers() {
        UserDao store = UserDao.getInstance();
        store.replaceAll(new ArrayList<>());
        store.add(admin());
        store.add(student());
    }

    /** 准备一份干净的资源数据，供删除用例使用 */
    private static void seedResources() {
        ResourceDao store = ResourceDao.getInstance();
        store.replaceAll(new ArrayList<>());
        store.add(new CampusResource("R001", "一号会议室", "教室",
                ResourceStatus.AVAILABLE, "教学楼 3 层", "可容纳 30 人"));
    }

    public static void runAll(TestRunner runner) {
        runner.run("注解写在接口方法上且运行期可读", () -> {
            try {
                OperationLog login = UserController.class
                        .getMethod("login", String.class, String.class)
                        .getAnnotation(OperationLog.class);
                Assert.isTrue(login != null, "login 上应能通过反射读到注解");
                Assert.equals("用户登录", login.value(), "注解 value 应为用户登录");
                Assert.equals(0, login.operatorArg(), "登录的操作人应取第 0 个参数");
                Assert.isTrue(login.recordCost(), "默认应记录耗时");
            } catch (NoSuchMethodException e) {
                throw new AssertionError("接口上找不到 login 方法：" + e.getMessage());
            }
        });

        runner.run("代理转发返回值与真实实现一致", () -> {
            clearLog();
            seedUsers();
            UserController controller = ControllerFactory.userController();
            Result<User> result = controller.login("admin", "123456");

            Assert.isTrue(result.isSuccess(), "内置账号应登录成功");
            Assert.equals("admin", result.getData().getUsername(), "返回的应是 admin 本人");
        });

        runner.run("成功操作写入日志并按参数取操作人", () -> {
            clearLog();
            seedUsers();
            ControllerFactory.userController().login("admin", "123456");

            List<String> lines = readLog();
            Assert.equals(1, lines.size(), "一次登录应只写一行日志");
            String line = lines.get(0);
            Assert.contains("用户登录", line, "日志应包含操作名称");
            Assert.contains("admin", line, "日志应包含操作人");
            Assert.contains("成功", line, "日志应标记成功");
            Assert.contains("ms", line, "默认应记录耗时");
        });

        runner.run("失败结果也写入日志", () -> {
            clearLog();
            seedUsers();
            ControllerFactory.userController().register("admin", "123456");

            String line = joinLog();
            Assert.contains("用户注册", line, "日志应包含操作名称");
            Assert.contains("失败", line, "重复注册应记为失败");
        });

        runner.run("操作人从 User 参数中自动识别", () -> {
            clearLog();
            seedResources();
            ResourceController controller = ControllerFactory.resourceController();
            controller.delete(student(), "R001");

            String line = joinLog();
            Assert.contains("删除资源", line, "日志应包含操作名称");
            Assert.contains("student", line, "操作人应取参数里的 User 账号");
            Assert.contains("失败", line, "学生删资源应记为失败");
        });

        runner.run("未标注的方法不写日志", () -> {
            clearLog();
            ControllerFactory.userController().findByUsername("admin");

            Assert.equals(0, readLog().size(), "未标注方法不应产生日志");
        });

        runner.run("同一控制器多次取用为同一代理", () -> {
            ControllerFactory.userController();
            Assert.isTrue(ControllerFactory.userController() == ControllerFactory.userController(),
                    "工厂应返回同一个代理对象");
        });
    }
}
