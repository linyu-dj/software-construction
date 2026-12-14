package campus.view;

import campus.common.Result;
import campus.controller.ReserveController;
import campus.controller.ResourceController;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.enums.ReserveStatus;
import campus.enums.ResourceStatus;
import campus.entity.User;
import campus.utils.ReflectUtil;
import campus.concurrent.AsyncExecutor;
import campus.concurrent.AsyncReportService;
import campus.concurrent.ReportBundle;
import campus.report.BorderDecorator;
import campus.report.Report;
import campus.report.StatisticsReportBuilder;
import campus.report.TextExportTarget;
import campus.report.TimestampDecorator;
import campus.report.TitleDecorator;
import campus.controller.BackupController;
import campus.storage.StorageFactory;

import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.function.Function;

/**
 * 管理员菜单视图（V4.0）。
 * <p>
 * 只做「读参数 → 调控制器 → 打结果」，不含权限判断与状态联动逻辑；
 * 审核能否通过、结论是 PASS 还是 REJECT、驳回原因是否必填，全部由业务层判定。
 * <p>
 * 菜单在 V3.1 的 1~8 基础上新增「查看全部待审核预约」，审核入口后移一位。
 */
public class AdminView {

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
    private static final String ADMIN_STATS = "10";

    /** 反射查看资源对象（V4.3） */
    private static final String ADMIN_REFLECT = "11";

    /** 线程池异步统计（V5.0） */
    private static final String ADMIN_ASYNC = "12";

    /** 导出统计报表（V5.1） */
    private static final String ADMIN_EXPORT = "13";

    /** 备份与恢复（V5.2） */
    private static final String ADMIN_STORAGE = "14";
    private static final String CHOICE_EXIT = "0";

    /** 审核子菜单 */
    private static final String AUDIT_PASS = "1";
    private static final String AUDIT_REJECT = "2";

    private final Scanner scanner;
    private final ResourceController resourceController;
    private final ReserveController reserveController;
    private final User operator;

    public AdminView(Scanner scanner, ResourceController resourceController,
                     ReserveController reserveController, User operator) {
        this.scanner = scanner;
        this.resourceController = resourceController;
        this.reserveController = reserveController;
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
        } else if (ADMIN_STATS.equals(choice)) {
            showStatistics();
        } else if (ADMIN_REFLECT.equals(choice)) {
            showObjectFields();
        } else if (ADMIN_ASYNC.equals(choice)) {
            showAsyncStatistics();
        } else if (ADMIN_EXPORT.equals(choice)) {
            exportStatisticsReport();
        } else if (ADMIN_STORAGE.equals(choice)) {
            backupRestore();
        } else {
            System.out.println("无效选项，请输入 1~14 或 0。");
        }
    }

    // ==================== 资源操作 ====================

    private void createResource() {
        MainView.printSection("新增校园资源");
        String name = MainView.readLine(scanner, "资源名称：");
        String type = MainView.readLine(scanner, "资源类型（教室/实验室/设备/场地）：");
        String location = MainView.readLine(scanner, "资源位置：");
        String description = MainView.readLine(scanner, "资源描述（可留空）：");

        MainView.printResult(resourceController.create(operator, name, type, location, description));
    }

    private void updateResource() {
        MainView.printSection("修改校园资源");
        String id = MainView.readLine(scanner, "资源编号：");
        String name = MainView.readLine(scanner, "新名称：");
        String type = MainView.readLine(scanner, "新类型：");
        String location = MainView.readLine(scanner, "新位置：");
        ResourceStatus status = readStatus();
        if (status == null) {
            return;
        }
        MainView.printResult(resourceController.update(operator, id, name, type, location, status));
    }

    /** 状态序号转枚举；输入非法时直接给提示并返回 null，由调用方放弃本次操作 */
    private ResourceStatus readStatus() {
        System.out.println("选择状态：[1] 可预约   [2] 占用   [3] 停用");
        String choice = MainView.readLine(scanner, "状态序号：");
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
        MainView.printSection("删除校园资源");
        String id = MainView.readLine(scanner, "资源编号：");
        MainView.printResult(resourceController.delete(operator, id));
    }

    private void showResourceList() {
        Result<List<CampusResource>> result = resourceController.listFor(operator);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        MainView.printResources(result.getData(), "全部资源");
    }

    private void searchResource() {
        MainView.printSection("按名称查询资源");
        String keyword = MainView.readLine(scanner, "请输入名称关键词（留空表示全部）：");
        Result<List<CampusResource>> result = resourceController.searchByName(operator, keyword);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        MainView.printResources(result.getData(), "匹配「" + keyword + "」的资源");
    }

    // ==================== 预约操作 ====================

    private void showAllReserves() {
        Result<List<ReserveRecord>> result = reserveController.listAll(operator);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        MainView.printReserves(result.getData(), "全部预约记录");
    }

    private void showPendingReserves() {
        Result<List<ReserveRecord>> result = reserveController.listPending(operator);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        MainView.printReserves(result.getData(), "待审核预约");
    }

    /**
     * 审核预约：先展示待审核队列，再按记录编号给出结论。
     * 驳回时必须填写原因——原因既会写进记录，也会回显给学生。
     */
    private void auditReserve() {
        MainView.printSection("预约审核");
        showPendingReserves();

        String recordId = MainView.readLine(scanner, "请输入要审核的记录编号：");
        System.out.println("请选择审核结果：[1] 通过    [2] 驳回    [0] 放弃");
        String choice = MainView.readLine(scanner, "审核结果：");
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
            rejectReason = MainView.readLine(scanner, "驳回原因：");
        }
        MainView.printResult(reserveController.audit(operator, recordId, approve, rejectReason));
    }

    private void searchReserves() {
        MainView.printSection("按条件查询预约");
        String resourceId = MainView.readLine(scanner, "资源编号（留空表示不限）：");
        String applicant = MainView.readLine(scanner, "申请人账号（留空表示不限）：");
        System.out.println("预约状态：[1] 待审核   [2] 已通过   [3] 已驳回   [4] 已取消   [0] 不限");
        String statusChoice = MainView.readLine(scanner, "状态序号：");
        ReserveStatus status = parseStatusChoice(statusChoice);

        Result<List<ReserveRecord>> result = reserveController.search(operator, resourceId, applicant, status);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        MainView.printReserves(result.getData(), "符合条件的预约");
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

    // ==================== V4.1 统计报表 ====================

    /** 汇总四块统计：资源状态、资源类型、预约状态、热门资源 Top3 */
    private void showStatistics() {
        MainView.printSection("数据统计报表");

        Result<Map<String, Long>> resourceStatus = resourceController.statusCount(operator);
        if (resourceStatus.isSuccess()) {
            printCountMap(resourceStatus.getData(), "资源状态分布", key -> {
                ResourceStatus status = ResourceStatus.parse(key);
                return status == null ? key : status.getLabel();
            });
        } else {
            System.out.println("操作未完成：" + resourceStatus.getMsg());
        }

        Result<Map<String, Long>> resourceType = resourceController.typeCount(operator);
        if (resourceType.isSuccess()) {
            printCountMap(resourceType.getData(), "资源类型分布", key -> key);
        } else {
            System.out.println("操作未完成：" + resourceType.getMsg());
        }

        Result<Map<String, Long>> reserveStatus = reserveController.statusCount(operator);
        if (reserveStatus.isSuccess()) {
            printCountMap(reserveStatus.getData(), "预约状态分布", key -> {
                ReserveStatus status = ReserveStatus.parse(key);
                return status == null ? key : status.getLabel();
            });
        } else {
            System.out.println("操作未完成：" + reserveStatus.getMsg());
        }

        Result<Map<String, Long>> hot = reserveController.hotResources(operator, 3);
        if (hot.isSuccess()) {
            printCountMap(hot.getData(), "热门资源 Top3（按已通过预约数）", key -> key);
        } else {
            System.out.println("操作未完成：" + hot.getMsg());
        }
    }

    /** 通用计数表：key 经标签函数转成展示名，value 为条数 */
    private void printCountMap(Map<String, Long> counts, String title, Function<String, String> labelOf) {
        System.out.println();
        System.out.println("---- " + title + " ----");
        if (counts == null || counts.isEmpty()) {
            System.out.println("暂无可统计数据。");
            return;
        }
        counts.forEach((key, value) ->
                System.out.printf("%-14s %d 条%n", labelOf.apply(key), value));
    }

    // ==================== 反射工具（V4.3） ====================

    /** 按编号取资源对象，用反射把全部字段摊开打印，便于核对内存里的真实值 */
    private void showObjectFields() {
        MainView.printSection("反射查看资源对象");
        String id = MainView.readLine(scanner, "资源编号：");
        Result<CampusResource> result = resourceController.findById(operator, id);
        if (!result.isSuccess()) {
            MainView.printResult(result);
            return;
        }
        System.out.println(ReflectUtil.describe(result.getData()));
        System.out.println();
        System.out.println("字段声明：");
        for (String line : ReflectUtil.fieldDescriptors(CampusResource.class)) {
            System.out.println("  " + line);
        }
    }
    // ==================== 线程池异步统计（V5.0） ====================

    /** 四块报表交给线程池并行生成，主线程只汇总打印并展示耗时 */
    private void showAsyncStatistics() {
        MainView.printSection("异步统计报表（线程池）");
        ReportBundle bundle = AsyncReportService.getInstance().generate(operator);
        if (!bundle.isSuccess()) {
            System.out.println("操作未完成：" + bundle.getMsg());
            return;
        }
        printCountMap(bundle.getResourceStatus(), "资源状态分布", key -> {
            ResourceStatus status = ResourceStatus.parse(key);
            return status == null ? key : status.getLabel();
        });
        printCountMap(bundle.getResourceType(), "资源类型分布", key -> key);
        printCountMap(bundle.getReserveStatus(), "预约状态分布", key -> {
            ReserveStatus status = ReserveStatus.parse(key);
            return status == null ? key : status.getLabel();
        });
        printCountMap(bundle.getHotResources(), "热门资源 Top3（按已通过预约数）", key -> key);
        System.out.println();
        System.out.println("四块报表并发耗时：" + bundle.getCostMillis() + "ms");
        AsyncExecutor pool = AsyncExecutor.getInstance();
        System.out.println("线程池状态：已提交 " + pool.getSubmittedCount()
                + "，已完成 " + pool.getCompletedCount()
                + "，活跃 " + pool.getActiveCount() + "，峰值线程 " + pool.getLargestPoolSize());
    }
    // ==================== 报表导出：装饰器 + 适配器（V5.1） ====================

    /** 四块统计适配成一张报表，套标题、时间戳与边框后导出为 CSV */
    private void exportStatisticsReport() {
        MainView.printSection("导出统计报表");
        ReportBundle bundle = AsyncReportService.getInstance().generate(operator);
        if (!bundle.isSuccess()) {
            System.out.println("操作未完成：" + bundle.getMsg());
            return;
        }
        Report report = new BorderDecorator(
                new TitleDecorator(new TimestampDecorator(StatisticsReportBuilder.build(bundle)),
                        "校园资源预约系统 · 数据统计报表"));
        int wrote = new TextExportTarget().write("statistics_report.csv", report.lines());
        System.out.println("已导出 statistics_report.csv，共 " + wrote + " 行。");
        System.out.println("前 3 行预览：");
        for (int i = 0; i < Math.min(3, report.lines().size()); i++) {
            System.out.println("  " + report.lines().get(i));
        }
    }
    // ==================== 备份与恢复：多存储（V5.2） ====================

    /** 备份与恢复共用入口：先展示当前存储模式，再按子选项执行 */
    private void backupRestore() {
        MainView.printSection("备份与恢复（多存储）");
        System.out.println("当前模式：" + StorageFactory.currentMode()
                + "，实现：" + StorageFactory.getStorage().name());
        System.out.println("[1] 备份数据    [2] 恢复数据");
        String choice = MainView.readLine(scanner, "请选择：");

        Result<Integer> result;
        if ("1".equals(choice)) {
            result = BackupController.getInstance().backup();
        } else if ("2".equals(choice)) {
            result = BackupController.getInstance().restore();
        } else {
            System.out.println("无效选项，已取消本次操作。");
            return;
        }
        MainView.printResult(result);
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
        System.out.println("[" + ADMIN_STATS + "] 数据统计报表    [" + ADMIN_REFLECT + "] 反射查看资源对象");
        System.out.println("[" + ADMIN_ASYNC + "] 异步统计报表（线程池）    [" + ADMIN_EXPORT + "] 导出统计报表");
        System.out.println("[" + ADMIN_STORAGE + "] 备份与恢复（多存储）");
        System.out.println("[" + CHOICE_EXIT + "] 退出");
        System.out.print("请输入选项：");
    }
}
