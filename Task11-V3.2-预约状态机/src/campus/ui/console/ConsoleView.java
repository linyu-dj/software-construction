package campus.ui.console;

import campus.common.Result;
import campus.common.Roles;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.entity.User;
import campus.service.ReserveRecordService;
import campus.service.ResourceService;
import campus.service.UserService;
import campus.utils.Validator;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

/**
 * 控制台主视图（V3.1）。
 * <p>
 * 视图层只做三件事：读输入、打印、把参数交给业务层。它不知道文件在哪，
 * 也不知道预约冲突怎么算，因此换一种呈现方式（比如以后的界面）不需要动业务代码。
 * <p>
 * 本类负责游客环节（登录 / 注册 / 退出）与登录后的角色分发；
 * 管理员与学生各自的菜单分别放在 AdminMenuView、StudentMenuView。
 */
public class ConsoleView {

    /** 游客菜单选项 */
    private static final String CHOICE_EXIT = "0";
    private static final String CHOICE_LOGIN = "1";
    private static final String CHOICE_REGISTER = "2";

    /** 预约表格里的时间只显示到分钟，避免一行挤满 */
    static final DateTimeFormatter TABLE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final UserService userService;
    private final ResourceService resourceService;
    private final ReserveRecordService reserveService;

    private final Scanner scanner = new Scanner(System.in);

    /** 三个业务对象由启动类装配好再传进来，视图不接触 dao */
    public ConsoleView(UserService userService, ResourceService resourceService,
                       ReserveRecordService reserveService) {
        this.userService = userService;
        this.resourceService = resourceService;
        this.reserveService = reserveService;
    }

    /** 程序入口调用：加载数据 → 打横幅 → 进游客菜单 */
    public void start() {
        try {
            initStorage();
            printBanner();
            runGuestLoop();
        } catch (Exception e) {
            System.out.println("系统异常，请稍后重试。");
        } finally {
            scanner.close();
        }
    }

    /**
     * 启动加载。
     * <p>
     * 视图只负责把业务层返回的提示打印出来；文件是否存在、要不要写默认数据，
     * 都由 service 判断、dao 执行，视图不碰 File 与流。
     */
    private void initStorage() {
        printNotice(userService.initialize());
        printNotice(resourceService.initialize());
        printNotice(reserveService.initialize());
    }

    private void printNotice(Result<Integer> result) {
        if (result.getMsg() != null && !result.getMsg().isEmpty()) {
            System.out.println(result.getMsg());
        }
    }

    // ==================== 游客环节 ====================

    private void runGuestLoop() {
        while (true) {
            printGuestMenu();
            String choice = scanner.nextLine().trim();

            if (CHOICE_EXIT.equals(choice)) {
                System.out.println("已退出系统，再见。");
                return;
            }

            try {
                if (CHOICE_LOGIN.equals(choice)) {
                    User user = login();
                    if (user == null) {
                        continue;
                    }
                    runSession(user);
                    return;
                }
                if (CHOICE_REGISTER.equals(choice)) {
                    register();
                } else {
                    System.out.println("无效选项，请输入 " + CHOICE_EXIT + "、" + CHOICE_LOGIN
                            + " 或 " + CHOICE_REGISTER + "。");
                }
            } catch (Exception e) {
                System.out.println("系统异常，请稍后重试。");
            }
        }
    }

    /** 登录：业务结果全部在 Result 里，成功才拿到 User */
    private User login() {
        printSection("用户登录");
        String username = readLine("账号：");
        String password = readLine("密码：");

        Result<User> result = userService.login(username, password);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return null;
        }
        printWelcome(result.getData());
        return result.getData();
    }

    private void register() {
        printSection("用户注册");
        String username = readLine("请输入新账号：");
        String password = readLine("请输入新密码（不少于 " + Validator.MIN_PASSWORD_LENGTH + " 位）：");

        Result<User> result = userService.register(username, password);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        System.out.println(result.getMsg());
        System.out.println("注册信息：" + result.getData());
    }

    // ==================== 角色分发 ====================

    private void runSession(User user) {
        if (Roles.ADMIN.equals(user.getRole())) {
            new AdminMenuView(scanner, resourceService, reserveService, user).run();
        } else {
            new StudentMenuView(scanner, resourceService, reserveService, user).run();
        }
    }

    // ==================== 打印工具（两个角色菜单共用） ====================

    static void printSection(String title) {
        System.out.println();
        System.out.println("---- " + title + " ----");
    }

    static String readLine(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    /** 本视图自己持有一个 Scanner，这里少写一遍参数 */
    private String readLine(String prompt) {
        return readLine(scanner, prompt);
    }

    /** Result 的统一打印口：成功打 msg，失败加前缀 */
    static void printResult(Result<?> result) {
        if (result.isSuccess()) {
            System.out.println(result.getMsg());
        } else {
            System.out.println("操作未完成：" + result.getMsg());
        }
    }

    static void printResources(List<CampusResource> resources, String title) {
        System.out.println();
        System.out.println("---- " + title + "（共 " + resources.size() + " 条）----");
        if (resources.isEmpty()) {
            System.out.println("暂无可展示的资源。");
            return;
        }
        System.out.printf("%-6s %-14s %-10s %-8s %s%n",
                "编号", "名称", "类型", "状态", "位置");
        resources.forEach(resource -> System.out.printf("%-6s %-14s %-10s %-8s %s%n",
                resource.getId(), resource.getName(), resource.getType(),
                resource.getStatus().getLabel(), resource.getLocation()));
    }

    static void printReserves(List<ReserveRecord> records, String title) {
        System.out.println();
        System.out.println("---- " + title + "（共 " + records.size() + " 条）----");
        if (records.isEmpty()) {
            System.out.println("暂无预约记录。");
            return;
        }
        System.out.printf("%-6s %-6s %-10s %-17s %-17s %-8s %-10s %s%n",
                "记录号", "资源", "申请人", "开始时间", "结束时间", "状态", "驳回原因", "备注");
        records.forEach(record -> System.out.printf("%-6s %-6s %-10s %-17s %-17s %-8s %-10s %s%n",
                record.getRecordId(), record.getResourceId(), record.getApplicantUsername(),
                record.getReserveStartTime().format(TABLE_TIME),
                record.getReserveEndTime().format(TABLE_TIME),
                record.getStatus().getLabel(),
                blankToDash(record.getRejectReason()),
                blankToDash(record.getRemark())));
    }

    /** 空串统一显示为短横线，避免表格出现空白列 */
    private static String blankToDash(String value) {
        return value == null || value.trim().isEmpty() ? "-" : value.trim();
    }

    private static void printBanner() {
        System.out.println("================================================");
        System.out.println("  校园资源预约系统  Campus Resource Reservation System");
        System.out.println("  版本 V3.2  预约审核流程与状态机");
        System.out.println("================================================");
    }

    private void printGuestMenu() {
        System.out.println();
        System.out.println("请选择操作：[" + CHOICE_LOGIN + "] 登录    ["
                + CHOICE_REGISTER + "] 注册    [" + CHOICE_EXIT + "] 退出");
        System.out.print("请输入选项：");
    }

    private static void printWelcome(User user) {
        boolean isAdmin = Roles.ADMIN.equals(user.getRole());
        System.out.println("------------------------------------------------");
        System.out.println("登录成功！欢迎您，" + user.getUsername() + "。");
        System.out.println("当前身份：" + (isAdmin ? "ADMIN" : "STUDENT"));
        System.out.println("注册时间：" + user.getRegisterTime());
        if (isAdmin) {
            System.out.println("可用权限：资源维护、预约审核与条件查询");
        } else {
            System.out.println("可用权限：浏览资源、提交与取消自己的预约");
        }
        System.out.println("------------------------------------------------");
    }
}
