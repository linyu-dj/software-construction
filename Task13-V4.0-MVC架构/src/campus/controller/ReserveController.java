package campus.controller;

import campus.common.Result;
import campus.entity.ReserveRecord;
import campus.entity.User;
import campus.enums.ReserveStatus;
import campus.service.ReserveRecordService;
import java.util.List;


/**
 * {name} 控制器（V4.0）。
 * <p>
 * 视图与业务之间的一层薄壳：把界面动作翻译成业务方法调用，再把 Result 原样交回视图。
 * 这一层不写业务规则、不碰文件，只负责「哪个界面动作对应哪个业务方法」，
 * 将来换视图（Swing、网页）时，替换的是 view，这里是稳定的接缝。
 */
public class ReserveController {

    private static final ReserveController INSTANCE = new ReserveController();

    private final ReserveRecordService reserveService;

    private ReserveController() {
        this.reserveService = ReserveRecordService.getInstance();
    }

    public static ReserveController getInstance() {
        return INSTANCE;
    }

    /** 启动加载：建文件、读预约数据 */
    public Result<Integer> initialize() {
        return reserveService.initialize();
    }

    public Result<ReserveRecord> submit(User applicant, String resourceId,
                                        String startText, String endText, String remark) {
        return reserveService.submit(applicant, resourceId, startText, endText, remark);
    }

    public Result<List<ReserveRecord>> listMine(User applicant) {
        return reserveService.listMine(applicant);
    }

    public Result<Void> cancel(User applicant, String recordId) {
        return reserveService.cancel(applicant, recordId);
    }

    public Result<List<ReserveRecord>> listAll(User operator) {
        return reserveService.listAll(operator);
    }

    public Result<List<ReserveRecord>> listPending(User operator) {
        return reserveService.listPending(operator);
    }

    public Result<Void> audit(User operator, String recordId, boolean approve, String rejectReason) {
        return reserveService.audit(operator, recordId, approve, rejectReason);
    }

    public Result<List<ReserveRecord>> search(User operator, String resourceId,
                                              String applicant, ReserveStatus status) {
        return reserveService.search(operator, resourceId, applicant, status);
    }

}
