package campus.ui.console;

import campus.common.Result;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.entity.User;
import campus.service.ReserveRecordService;
import campus.service.ResourceService;
import campus.utils.TimeUtil;

import java.util.Collections;
import java.util.List;
import java.util.Scanner;

/**
 * 学生菜单视图（V3.1）。
 * <p>
 * 权限过滤不在本类做：学生只能看到可预约资源、只能操作自己的预约，
 * 这两条规则由业务层判断，视图即使被改动也拿不到越权数据。
 */
public class StudentMenuView {

    /** 学生菜单选项 */
    private static final String STUDENT_LIST = "1";
    private static final String STUDENT_SEARCH = "2";
    private static final String STUDENT_SUBMIT = "3";
    private static final String STUDENT_MINE = "4";
    private static final String STUDENT_CANCEL = "5";
    private static final String CHOICE_EXIT = "0";

    private final Scanner scanner;
    private final ResourceService resourceService;
    private final ReserveRecordService reserveService;
    private final User operator;

    public StudentMenuView(Scanner scanner, ResourceService resourceService,
                           ReserveRecordService reserveService, User operator) {
        this.scanner = scanner;
        this.resourceService = resourceService;
        this.reserveService = reserveService;
        this.operator = operator;
    }

    /** 学生主循环：0 退出，1~5 分发 */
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
        if (STUDENT_LIST.equals(choice)) {
            showResourceList();
        } else if (STUDENT_SEARCH.equals(choice)) {
            searchResource();
        } else if (STUDENT_SUBMIT.equals(choice)) {
            submitReserve();
        } else if (STUDENT_MINE.equals(choice)) {
            showMyReserves();
        } else if (STUDENT_CANCEL.equals(choice)) {
            cancelReserve();
        } else {
            System.out.println("无效选项，请输入 1~5 或 0。");
        }
    }

    private void showResourceList() {
        Result<List<CampusResource>> result = resourceService.listFor(operator);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        ConsoleView.printResources(result.getData(), "可预约资源");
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

    private void submitReserve() {
        ConsoleView.printSection("提交预约申请");
        showResourceListQuietly();

        String resourceId = ConsoleView.readLine(scanner, "请输入要预约的资源编号：");
        String startText = ConsoleView.readLine(scanner,
                "预约开始时间（" + TimeUtil.INPUT_PATTERN_HINT + "）：");
        String endText = ConsoleView.readLine(scanner,
                "预约结束时间（" + TimeUtil.INPUT_PATTERN_HINT + "）：");
        String remark = ConsoleView.readLine(scanner, "备注（可留空）：");

        Result<ReserveRecord> result = reserveService.submit(operator, resourceId, startText, endText, remark);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        System.out.println(result.getMsg());
        ConsoleView.printReserves(Collections.singletonList(result.getData()), "本次提交的预约");
    }

    private void showMyReserves() {
        Result<List<ReserveRecord>> result = reserveService.listMine(operator);
        if (!result.isSuccess()) {
            System.out.println("操作未完成：" + result.getMsg());
            return;
        }
        ConsoleView.printReserves(result.getData(), "我的预约（含状态与驳回原因）");
    }

    private void cancelReserve() {
        ConsoleView.printSection("取消预约申请");
        String recordId = ConsoleView.readLine(scanner, "请输入预约记录编号（如 B001）：");
        ConsoleView.printResult(reserveService.cancel(operator, recordId));
    }

    /** 提交预约前先展示可选资源，查询失败不打断后面的填写流程 */
    private void showResourceListQuietly() {
        Result<List<CampusResource>> result = resourceService.listFor(operator);
        if (result.isSuccess()) {
            ConsoleView.printResources(result.getData(), "可预约资源");
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("---- 学生菜单 ----");
        System.out.println("[" + STUDENT_LIST + "] 查询可预约资源    [" + STUDENT_SEARCH + "] 按名称查询");
        System.out.println("[" + STUDENT_SUBMIT + "] 提交预约    [" + STUDENT_MINE + "] 我的预约    ["
                + STUDENT_CANCEL + "] 取消预约");
        System.out.println("[" + CHOICE_EXIT + "] 退出");
        System.out.print("请输入选项：");
    }
}
