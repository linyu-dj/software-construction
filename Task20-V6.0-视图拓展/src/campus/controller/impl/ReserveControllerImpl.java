package campus.controller.impl;

import campus.common.Result;
import campus.controller.ReserveController;
import campus.entity.ReserveRecord;
import campus.entity.User;
import campus.enums.ReserveStatus;
import campus.service.ReserveRecordService;

import java.util.List;
import java.util.Map;

/**
 * 预约控制器实现（V4.2）。
 * 审核能不能通过、驳回原因是否必填仍然由 ReserveRecordService 判定，
 * 这一层只转发；日志由代理在接口方法外层完成。
 */
public class ReserveControllerImpl implements ReserveController {

    private static final ReserveControllerImpl INSTANCE = new ReserveControllerImpl();

    private final ReserveRecordService reserveService;

    private ReserveControllerImpl() {
        this.reserveService = ReserveRecordService.getInstance();
    }

    public static ReserveControllerImpl getInstance() {
        return INSTANCE;
    }

    @Override
    public Result<Integer> initialize() {
        return reserveService.initialize();
    }

    @Override
    public Result<ReserveRecord> submit(User applicant, String resourceId,
                                        String startText, String endText, String remark) {
        return reserveService.submit(applicant, resourceId, startText, endText, remark);
    }

    @Override
    public Result<List<ReserveRecord>> listMine(User applicant) {
        return reserveService.listMine(applicant);
    }

    @Override
    public Result<Void> cancel(User applicant, String recordId) {
        return reserveService.cancel(applicant, recordId);
    }

    @Override
    public Result<List<ReserveRecord>> listAll(User operator) {
        return reserveService.listAll(operator);
    }

    @Override
    public Result<List<ReserveRecord>> listPending(User operator) {
        return reserveService.listPending(operator);
    }

    @Override
    public Result<Void> audit(User operator, String recordId, boolean approve, String rejectReason) {
        return reserveService.audit(operator, recordId, approve, rejectReason);
    }

    @Override
    public Result<List<ReserveRecord>> search(User operator, String resourceId,
                                              String applicant, ReserveStatus status) {
        return reserveService.search(operator, resourceId, applicant, status);
    }

    @Override
    public Result<Map<String, Long>> statusCount(User operator) {
        return reserveService.statusCount(operator);
    }

    @Override
    public Result<Map<String, Long>> hotResources(User operator, int topN) {
        return reserveService.hotResources(operator, topN);
    }
}
