package campus.controller;

import campus.common.Result;
import campus.entity.ReserveRecord;
import campus.entity.User;
import campus.enums.ReserveStatus;
import campus.service.ReserveRecordService;
import java.util.List;
import java.util.Map;

/**
 * 预约控制器（V4.0）。
 * 只做转发：界面动作进来，业务结果出去。审核能不能通过、驳回原因是否必填，
 * 全部由 ReserveRecordService 判定，本类不写任何 if。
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

    public Result<Map<String, Long>> statusCount(User operator) {
        return reserveService.statusCount(operator);
    }

    public Result<Map<String, Long>> hotResources(User operator, int topN) {
        return reserveService.hotResources(operator, topN);
    }
}
