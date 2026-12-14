package campus.controller;

import campus.annotation.OperationLog;
import campus.common.Result;
import campus.entity.ReserveRecord;
import campus.entity.User;
import campus.enums.ReserveStatus;
import java.util.List;
import java.util.Map;

/**
 * 预约控制器接口（V4.2）。
 * <p>
 * 提交、取消、审核三个动作会改变预约状态或资源状态，必须留痕；
 * 列表与统计属于阅读行为，不记日志。
 */
public interface ReserveController {

    Result<Integer> initialize();

    @OperationLog(value = "提交预约")
    Result<ReserveRecord> submit(User applicant, String resourceId,
                                 String startText, String endText, String remark);

    Result<List<ReserveRecord>> listMine(User applicant);

    @OperationLog(value = "取消预约")
    Result<Void> cancel(User applicant, String recordId);

    Result<List<ReserveRecord>> listAll(User operator);

    Result<List<ReserveRecord>> listPending(User operator);

    @OperationLog(value = "审核预约")
    Result<Void> audit(User operator, String recordId, boolean approve, String rejectReason);

    Result<List<ReserveRecord>> search(User operator, String resourceId,
                                       String applicant, ReserveStatus status);

    Result<Map<String, Long>> statusCount(User operator);

    Result<Map<String, Long>> hotResources(User operator, int topN);
}
