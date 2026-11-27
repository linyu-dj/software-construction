package campus.ui.console;

import campus.common.Result;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.entity.ReserveStatus;
import campus.entity.ResourceStatus;
import campus.entity.User;
import campus.service.ReserveRecordService;
import campus.service.ResourceService;

import java.util.List;
import java.util.Scanner;

/**
 * 管理员菜单视图（V3.2）。
 * <p>
 * 只做「读参数 → 调 service → 打结果」，不含权限判断与状态联动逻辑；
 * 审核能否通过、结论是 PASS 还是 REJECT、驳回原因是否必填，全部由业务层判定。
 * <p>
 * 菜单在 V3.1 的 1~8 基础上新增「查看全部待审核预约」，审核入口后移一位。
 */
public class AdminMenuView {

    /** 管理员菜单选项 */
    private static final String ADMIN_CREATE = "1";
    private static final String ADMIN_LIST = "2";
    private static final String ADMIN_SEARCH = "3";
    private static final String ADMIN_UPDATE = "4";
    private static final String ADMIN_DELETE = "5";
    private static final String ADMIN_RESERVE_LIST = "6";
    private static final String ADMIN_RESERVE_PENDING = "7";
    private static final String ADMIN_RESERVE_AUDIT = "8";
    private static final String ADMIN_RESERVE_SEARCH = "9";
    private static final String CHOICE_EXIT = "0";

    /** 审核子菜单 */
    private static final String AUDIT_PASS = "1";
    private static final String AUDIT_REJECT = "2";

    private final Scanner scanner;
    private final ResourceService resourceService;
    private final ReserveRecordService reserveService;
    private final User operator;

    public AdminMenuView(Scanner scanner, ResourceService resourceService,
                         ReserveRecordService reserveService, User operator) {
        this.scanner = scanner;
        this.resourceService = resourceService;
        this.reserveService = reserveService;
        this.operator = operator;
    }

    /** 管理员主循环：0 退出，1~9 分发 */
    public void run() {
        while (true) {
            printMenu();
            String choice = scanner.nextLine().trim();
            if (CHOICE_EXIT.equals(choice)) {
                System.out.println("已退出系统，再见。");
                return;
            }
            try {
                dispatch(choice);
            } catch (Exception e) {
                System.out.println("系统异常，请稍后重试。");
            }
        }
    }

    private void dispatch(String choice) {
        if (ADMIN_CREATE.equals(choice)) {
            createResource();
        } else if (ADMIN_LIST.equals(choice)) {
            showResourceList();
        } else if (ADMIN_SEARCH.equals(choice)) {
            searchResource();
        } else if (ADMIN_UPDATE.equals(choice)) {
            updateResource();
        } else if (ADMIN_DELETE.equals(choice)) {
            deleteResource();
        } else if (ADMIN_RESERVE_LIST.equals(choice)) {
            showAllReserves();
        } else if (ADMIN_RESERVE_PENDING.equals(choice)) {
            showPendingReserves();
        } else if (ADMIN_RESERVE_AUDIT.equals(choice)) {
            auditReserve();
        } else if (ADMIN_RESERVE_SEARCH.equals(choice)) {
            searchReserves();
        } else {
            System.out.println("无效选项，请输入 1~9 或 0。");
        }
    }

    // ==================== 资源操作 ====================

    private void createResource() {
        ConsoleView.printSection("新增校园资源");
        String name = ConsoleView.readLine(scanner, "资源名称：");
        String type = ConsoleView.readLine(scanner, "资源类型（教室/实验室/设备/场地）：");
        String location = ConsoleView.readLine(scanner, "资源位置：");
        String description = ConsoleView.readLine(scanner, "资源描述（可留空）：");

        ConsoleView.printResult(resourceService.create(operator, name, type, location, description));
    }

    private void updateResource() {
        ConsoleView.printSection("修改校园资源");
        String id = ConsoleView.readLine(scanner, "资源编号：");
        String name = ConsoleView.readLine(scanner, "新名称：");
        String type = ConsoleView.readLine(scanner, "新类型：");
        String location = ConsoleView.readLine(scanner, "新位置：");
        ResourceStatus status = readStatus();
        if (status == null) {
            return;
        }
        ConsoleView.printResult(resourceService.update(operator, id, name, type, location, status));
    }

    /** 状态序号转枚举；输入非法时直接给提示并返回 null，由调用方放弃本次操作 */
    private ResourceStatus readStatus() {
        System.out.println("选择状态：[1] 可预约   [2] 占用   [3] 停用");
        String choice = ConsoleView.readLine(scanner, "状态序号：");
        switch (choice) {
            case "1":
                return ResourceStatus.AVAILABLE;
            case "2":
                return ResourceStatus.OCCUPIED;
            case "3":
                return ResourceStatus.DISABLED;
            default:
                break;
        }
        System.out.println("操作未完成：状态序号只能是 1、2 或 3。");
        return null;
    }

    private void deleteResource() {
        ConsoleView.printSection("删除校园资源");
        String id = ConsoleView.readLine(scanner, "资源编号：");
        ConsoleView.printResult(resourceService.delete(operator, id));
    }

    private void showResourceList() {
        Result<List<CampusResource>> result = resourceService.listFor(operator);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        ConsoleView.printResources(result.getData(), "全部资源");
    }

    private void searchResource() {
        ConsoleView.printSection("按名称查询资源");
        String keyword = ConsoleView.readLine(scanner, "请输入名称关键词（留空表示全部）：");
        Result<List<CampusResource>> result = resourceService.searchByName(operator, keyword);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        ConsoleView.printResources(result.getData(), "匹配「" + keyword + "」的资源");
    }

    // ==================== 预约操作 ====================

    private void showAllReserves() {
        Result<List<ReserveRecord>> result = reserveService.listAll(operator);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        ConsoleView.printReserves(result.getData(), "全部预约记录");
    }

    private void showPendingReserves() {
        Result<List<ReserveRecord>> result = reserveService.listPending(operator);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        ConsoleView.printReserves(result.getData(), "待审核预约");
    }

    /**
     * 审核预约：先展示待审核队列，再按记录编号给出结论。
     * 驳回时必须填写原因——原因既会写进记录，也会回显给学生。
     */
    private void auditReserve() {
        ConsoleView.printSection("预约审核");
        showPendingReserves();

        String recordId = ConsoleView.readLine(scanner, "请输入要审核的记录编号：");
        System.out.println("请选择审核结果：[1] 通过    [2] 驳回    [0] 放弃");
        String choice = ConsoleView.readLine(scanner, "审核结果：");
        if (CHOICE_EXIT.equals(choice)) {
            System.out.println("已放弃本次审核。");
            return;
        }
        if (!AUDIT_PASS.equals(choice) && !AUDIT_REJECT.equals(choice)) {
            System.out.println("操作未完成：审核结果只能是 1 或 2。");
            return;
        }
        boolean approve = AUDIT_PASS.equals(choice);
        String rejectReason = "";
        if (!approve) {
            rejectReason = ConsoleView.readLine(scanner, "驳回原因：");
        }
        ConsoleView.printResult(reserveService.audit(operator, recordId, approve, rejectReason));
    }

    private void searchReserves() {
        ConsoleView.printSection("按条件查询预约");
        String resourceId = ConsoleView.readLine(scanner, "资源编号（留空表示不限）：");
        String applicant = ConsoleView.readLine(scanner, "申请人账号（留空表示不限）：");
        System.out.println("预约状态：[1] 待审核   [2] 已通过   [3] 已驳回   [4] 已取消   [0] 不限");
        String statusChoice = ConsoleView.readLine(scanner, "状态序号：");
        ReserveStatus status = parseStatusChoice(statusChoice);

        Result<List<ReserveRecord>> result = reserveService.search(operator, resourceId, applicant, status);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        ConsoleView.printReserves(result.getData(), "符合条件的预约");
    }

    /** 序号转预约状态；空串或 0 表示不限，返回 null 交给业务层按「不过滤」处理 */
    private ReserveStatus parseStatusChoice(String choice) {
        if ("1".equals(choice)) {
            return ReserveStatus.PENDING;
        }
        if ("2".equals(choice)) {
            return ReserveStatus.PASS;
        }
        if ("3".equals(choice)) {
            return ReserveStatus.REJECT;
        }
        if ("4".equals(choice)) {
            return ReserveStatus.CANCEL;
        }
        return null;
    }

    private void printMenu() {
        System.out.println();
        System.out.println("---- 管理员菜单 ----");
        System.out.println("[" + ADMIN_CREATE + "] 新增资源    [" + ADMIN_LIST + "] 查询全部资源    ["
                + ADMIN_SEARCH + "] 按名称查询");
        System.out.println("[" + ADMIN_UPDATE + "] 修改资源    [" + ADMIN_DELETE + "] 删除资源");
        System.out.println("[" + ADMIN_RESERVE_LIST + "] 查询全部预约    ["
                + ADMIN_RESERVE_PENDING + "] 待审核预约");
        System.out.println("[" + ADMIN_RESERVE_AUDIT + "] 审核预约    ["
                + ADMIN_RESERVE_SEARCH + "] 条件查询预约");
        System.out.println("[" + CHOICE_EXIT + "] 退出");
        System.out.print("请输入选项：");
    }
}
