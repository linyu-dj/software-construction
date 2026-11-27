package campus.service;

import campus.common.Result;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.entity.ReserveStatus;
import campus.entity.ResourceStatus;
import campus.entity.User;
import campus.exception.BusinessException;
import campus.exception.EmptyParamException;
import campus.exception.InvalidReserveStateException;
import campus.exception.PermissionDeniedException;
import campus.exception.ReserveNotFoundException;
import campus.exception.ResourceNotFoundException;
import campus.exception.TimeConflictException;
import campus.dao.ReserveRecordDao;
import campus.dao.ResourceDao;
import campus.utils.FileUtil;
import campus.utils.TimeUtil;
import campus.utils.Validator;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 预约业务类（V3.1），位于 service 层，协调预约与资源两条业务线的状态。
 * <p>
 * 这一层只处理业务流程：时间校验、状态联动、权限判断、条件检索。
 * 审核通过要改资源状态，取消已通过的预约要把资源放回来，删除资源要先看有没有
 * 已通过的预约——这些联动在本层完成，文件读写交给 dao，菜单与打印交给 ui.console。
 * <p>
 * 本类不出现 Scanner 与 System.out，也不拼接表格，只返回 Result。
 * <p>
 * 方法契约：全部返回 Result；业务校验失败抛自定义异常，方法内部捕获后转成
 * Result.fail。异常保证「不满足即中止」，Result 负责向视图层交付可读结论。
 */
public class ReserveRecordService {

    private final ReserveRecordDao reserveDao;
    private final ResourceDao resourceDao;

    /** 由启动类注入两个 DAO */
    public ReserveRecordService(ReserveRecordDao reserveDao, ResourceDao resourceDao) {
        this.reserveDao = reserveDao;
        this.resourceDao = resourceDao;
    }

    /** 启动加载：确保数据文件存在 → 读入内存。返回的 msg 由界面层打印。 */
    public Result<Integer> initialize() {
        StringBuilder notice = new StringBuilder();
        if (reserveDao.ensureFile()) {
            notice.append("未找到预约数据文件，已自动创建 ").append(FileUtil.RESERVE_FILE).append("。");
        }
        reserveDao.load();
        notice.append("已从 ").append(FileUtil.RESERVE_FILE).append(" 加载 ")
                .append(reserveDao.size()).append(" 条预约记录。");
        return Result.success(notice.toString(), reserveDao.size());
    }

    // ==================== 学生操作 ====================

    /**
     * 提交预约申请。
     * <p>
     * 校验顺序很重要：先时间格式与前后关系，再资源状态，最后时间冲突。
     * 顺序不对会出现「资源不可约」和「时间填错了」同时成立时先报哪个的问题，
     * 现在的顺序让用户先看到最容易改的错误。
     */
    public Result<ReserveRecord> submit(User applicant, String resourceId,
                                        String startText, String endText, String remark) {
        try {
            Validator.requireStudent(applicant, "提交预约申请");
            Validator.requireNonBlank(resourceId, "资源编号");

            LocalDateTime startTime = parseTime(startText, "预约开始时间");
            LocalDateTime endTime = parseTime(endText, "预约结束时间");
            requireTimeRange(startTime, endTime);

            CampusResource resource = resourceDao.findById(resourceId.trim())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "未找到编号为 " + resourceId + " 的资源。"));
            if (resource.getStatus() != ResourceStatus.AVAILABLE) {
                throw new BusinessException("资源 " + resource.getId() + " 当前状态为「"
                        + resource.getStatus().getLabel() + "」，不可预约。");
            }
            requireNoTimeConflict(resource.getId(), startTime, endTime, null);

            ReserveRecord record = new ReserveRecord(
                    reserveDao.nextId(), resource.getId(), applicant.getUsername(),
                    LocalDateTime.now(), startTime, endTime, ReserveStatus.PENDING,
                    remark == null ? "" : remark.trim());
            reserveDao.add(record);
            reserveDao.append(record);
            return Result.success("预约提交成功，记录编号 " + record.getRecordId()
                    + "，当前状态「待审核」，请等待管理员审核。", record);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /** 查询我的预约：只返回当前登录学生的记录 */
    public Result<List<ReserveRecord>> listMine(User applicant) {
        try {
            Validator.requireStudent(applicant, "查询我的预约");
            List<ReserveRecord> records = reserveDao.findByApplicant(applicant.getUsername());
            return Result.success("查询成功，您共有 " + records.size() + " 条预约记录。", records);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 取消预约：待审核与已通过可以取消，已驳回与已取消不能再取消。
     * 取消一条已通过的预约时，资源要放回可预约状态。
     */
    public Result<Void> cancel(User applicant, String recordId) {
        try {
            Validator.requireStudent(applicant, "取消预约");
            Validator.requireNonBlank(recordId, "预约记录编号");

            ReserveRecord record = reserveDao.findById(recordId.trim())
                    .orElseThrow(() -> new ReserveNotFoundException(
                            "未找到编号为 " + recordId + " 的预约记录。"));
            if (!record.getApplicantUsername().equals(applicant.getUsername())) {
                throw new PermissionDeniedException("无权取消他人的预约记录 " + record.getRecordId() + "。");
            }
            if (record.getStatus().isFinal()) {
                throw new InvalidReserveStateException("预约 " + record.getRecordId() + " 当前状态为「"
                        + record.getStatus().getLabel() + "」，不能取消。");
            }

            boolean wasPass = record.getStatus() == ReserveStatus.PASS;
            record.setStatus(ReserveStatus.CANCEL);
            reserveDao.saveAll(reserveDao.snapshot());

            if (wasPass) {
                restoreResource(record.getResourceId());
            }
            return Result.success("预约 " + record.getRecordId() + " 已取消"
                    + (wasPass ? "，资源 " + record.getResourceId() + " 已恢复为可预约。" : "。"));
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // ==================== 管理员操作 ====================

    /** 查询全部预约记录 */
    public Result<List<ReserveRecord>> listAll(User operator) {
        try {
            Validator.requireAdmin(operator, "查询全部预约");
            List<ReserveRecord> records = reserveDao.snapshot().stream()
                    .sorted(Comparator.comparing(ReserveRecord::getRecordId))
                    .collect(Collectors.toList());
            return Result.success("查询成功，系统共有 " + records.size() + " 条预约记录。", records);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 审核预约：通过则资源置为占用，驳回则资源不动。
     * 只允许审核「待审核」的记录，避免对已通过的记录重复审核。
     */
    public Result<Void> audit(User operator, String recordId, boolean approve) {
        try {
            Validator.requireAdmin(operator, "审核预约");
            Validator.requireNonBlank(recordId, "预约记录编号");

            ReserveRecord record = reserveDao.findById(recordId.trim())
                    .orElseThrow(() -> new ReserveNotFoundException(
                            "未找到编号为 " + recordId + " 的预约记录。"));
            if (record.getStatus() != ReserveStatus.PENDING) {
                throw new InvalidReserveStateException("预约 " + record.getRecordId() + " 当前状态为「"
                        + record.getStatus().getLabel() + "」，不能再次审核。");
            }

            if (approve) {
                requireNoTimeConflict(record.getResourceId(), record.getReserveStartTime(),
                        record.getReserveEndTime(), record.getRecordId());
                CampusResource resource = resourceDao.findById(record.getResourceId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "预约关联的资源 " + record.getResourceId() + " 已不存在，无法通过。"));
                resource.setStatus(ResourceStatus.OCCUPIED);
                record.setStatus(ReserveStatus.PASS);
                reserveDao.saveAll(reserveDao.snapshot());
                resourceDao.saveAll(resourceDao.snapshot());
                return Result.success("审核通过：预约 " + record.getRecordId()
                        + " 已通过，资源 " + resource.getId() + " 已置为「占用」。");
            }

            record.setStatus(ReserveStatus.REJECT);
            reserveDao.saveAll(reserveDao.snapshot());
            return Result.success("审核驳回：预约 " + record.getRecordId() + " 已驳回，资源状态未变更。");
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /** 按条件查询预约：资源编号、申请人、状态，条件留空表示不限 */
    public Result<List<ReserveRecord>> search(User operator, String resourceId,
                                              String applicant, ReserveStatus status) {
        try {
            Validator.requireAdmin(operator, "条件查询预约");
            List<ReserveRecord> records = reserveDao.search(resourceId, applicant, status);
            return Result.success("查询成功，符合条件的预约共 " + records.size() + " 条。", records);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // ==================== 内部工具 ====================

    /** 解析时间文本，为空或格式不对统一提示，不让 null 流到后面 */
    private static LocalDateTime parseTime(String text, String label) {
        if (text == null || text.trim().isEmpty()) {
            throw new EmptyParamException(label + "不能为空。");
        }
        LocalDateTime parsed = TimeUtil.parse(text);
        if (parsed == null) {
            throw new BusinessException(label + "格式不正确，请按 "
                    + TimeUtil.INPUT_PATTERN_HINT + " 填写，例如 2026-11-20 14:00。");
        }
        return parsed;
    }

    /** 起止时间关系：开始必须早于结束，结束必须晚于当前时刻 */
    private static void requireTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if (!startTime.isBefore(endTime)) {
            throw new BusinessException("预约开始时间必须早于结束时间。");
        }
        if (!endTime.isAfter(LocalDateTime.now())) {
            throw new BusinessException("预约结束时间必须晚于当前时间。");
        }
    }

    /**
     * 冲突校验：同一资源下，待审核（PENDING）与已通过（PASS）的预约都算占用，
     * 本段时间与之重叠则禁止提交或审核通过。已驳回、已取消的记录不占时段。
     * 边界相接不算冲突——8:00-10:00 与 10:00-12:00 可以并存。
     * excludeRecordId 用于审核时排除记录自身，避免与自己比较。
     */
    private void requireNoTimeConflict(String resourceId, LocalDateTime startTime,
                                      LocalDateTime endTime, String excludeRecordId) {
        List<ReserveRecord> existing = reserveDao.findByResource(resourceId);
        for (ReserveRecord record : existing) {
            if (record.getStatus() == ReserveStatus.REJECT
                    || record.getStatus() == ReserveStatus.CANCEL) {
                continue;
            }
            if (record.getRecordId().equals(excludeRecordId)) {
                continue;
            }
            boolean overlaps = record.getReserveStartTime().isBefore(endTime)
                    && startTime.isBefore(record.getReserveEndTime());
            if (overlaps) {
                throw new TimeConflictException("资源 " + resourceId + " 在 "
                        + TimeUtil.formatShort(record.getReserveStartTime()) + " 至 "
                        + TimeUtil.formatShort(record.getReserveEndTime())
                        + " 已有" + record.getStatus().getLabel() + "的预约（"
                        + record.getRecordId() + "），时间段冲突。");
            }
        }
    }

    /** 已通过的预约被取消后，让资源恢复为可预约；资源已不存在则跳过 */
    private void restoreResource(String resourceId) {
        resourceDao.findById(resourceId).ifPresent(resource -> {
            if (resource.getStatus() == ResourceStatus.OCCUPIED) {
                resource.setStatus(ResourceStatus.AVAILABLE);
                resourceDao.saveAll(resourceDao.snapshot());
            }
        });
    }
}
