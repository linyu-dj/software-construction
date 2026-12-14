package campus.service;

import campus.common.Result;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.enums.ReserveStatus;
import campus.enums.ResourceStatus;
import campus.entity.User;
import campus.exception.BusinessException;
import campus.exception.EmptyParamException;
import campus.exception.InvalidReserveStateException;
import campus.exception.PermissionDeniedException;
import campus.exception.ReserveNotFoundException;
import campus.exception.ResourceNotFoundException;
import campus.exception.ResourceOccupiedException;
import campus.exception.TimeConflictException;
import campus.dao.DaoFactory;
import campus.dao.ReserveRecordDao;
import campus.dao.ResourceDao;
import campus.utils.FileUtil;
import campus.utils.TimeUtil;
import campus.utils.Validator;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 预约业务类（V3.2），负责预约状态机与资源联动。
 * <p>
 * 状态规则只有一份，来自 ReserveStatus.canTransferTo：
 * PENDING → PASS / REJECT / CANCEL，PASS → CANCEL，REJECT 与 CANCEL 为终态。
 * 本类每次改状态前先问一次「这条边合不合法」，不合法直接抛异常，
 * 因此「已驳回不能再审」「已取消不能二次取消」「已通过不能驳回」三种情况被同一条规则覆盖。
 * <p>
 * 资源联动：审核通过把资源置为 OCCUPIED 并回填 auditTime；驳回只写原因、不动资源；
 * 取消一条已通过的预约要把资源放回 AVAILABLE；资源处于 OCCUPIED 时禁止新预约提交。
 * <p>
 * 本类不出现 Scanner 与 System.out，也不拼接表格，只返回 Result。
 */
public class ReserveRecordService {

    /** 饿汉式单例：类加载时创建唯一业务入口 */
    private static final ReserveRecordService INSTANCE = new ReserveRecordService();

    private final ReserveRecordDao reserveDao;
    private final ResourceDao resourceDao;

    /** 私有构造：两个 DAO 都由简单工厂发放 */
    private ReserveRecordService() {
        this.reserveDao = DaoFactory.getReserveRecordDao();
        this.resourceDao = DaoFactory.getResourceDao();
    }

    /** 全局唯一入口 */
    public static ReserveRecordService getInstance() {
        return INSTANCE;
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
     * 校验顺序：时间格式与先后关系 → 资源是否可预约 → 时间是否冲突。
     * 资源已经 OCCUPIED（被别人的预约占着）时直接抛 ResourceOccupiedException，
     * 这是 V3.2 新增的一条硬规则：被占用的资源不接受新申请。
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
                throw new ResourceOccupiedException("资源 " + resource.getId() + " 当前状态为「"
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

    /** 查询我的全部预约：状态与驳回原因都在返回的记录里，由视图决定怎么展示 */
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
     * 取消预约：只允许 PENDING → CANCEL 与 PASS → CANCEL 两条边。
     * 已驳回、已取消的记录已经在终点，状态机直接拒绝；
     * 取消一条已通过的预约，资源要放回可预约状态。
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
            if (!record.getStatus().canTransferTo(ReserveStatus.CANCEL)) {
                throw invalidTransfer(record, ReserveStatus.CANCEL, "不能取消");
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

    /** 查看全部待审核预约：只挑 PENDING，审核前先看清队列 */
    public Result<List<ReserveRecord>> listPending(User operator) {
        try {
            Validator.requireAdmin(operator, "查询待审核预约");
            List<ReserveRecord> records = reserveDao.snapshot().stream()
                    .filter(record -> record.getStatus() == ReserveStatus.PENDING)
                    .sorted(Comparator.comparing(ReserveRecord::getRecordId))
                    .collect(Collectors.toList());
            return Result.success("查询成功，当前待审核预约共 " + records.size() + " 条。", records);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 审核预约：只有 PENDING 可以被审核，且审核只能走 PENDING → PASS 或 PENDING → REJECT。
     * <p>
     * 通过：先做一次冲突复核（等待期里可能又通过了别的申请），资源置 OCCUPIED，回填 auditTime；
     * 驳回：必须写明原因，原因写入记录，资源状态保持不变，同样回填 auditTime。
     */
    public Result<Void> audit(User operator, String recordId, boolean approve, String rejectReason) {
        try {
            Validator.requireAdmin(operator, "审核预约");
            Validator.requireNonBlank(recordId, "预约记录编号");

            ReserveRecord record = reserveDao.findById(recordId.trim())
                    .orElseThrow(() -> new ReserveNotFoundException(
                            "未找到编号为 " + recordId + " 的预约记录。"));
            ReserveStatus target = approve ? ReserveStatus.PASS : ReserveStatus.REJECT;
            if (!record.getStatus().canTransferTo(target)) {
                throw invalidTransfer(record, target, "不能" + (approve ? "通过" : "驳回"));
            }

            LocalDateTime auditTime = LocalDateTime.now();
            if (approve) {
                requireNoTimeConflict(record.getResourceId(), record.getReserveStartTime(),
                        record.getReserveEndTime(), record.getRecordId());
                CampusResource resource = resourceDao.findById(record.getResourceId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "预约关联的资源 " + record.getResourceId() + " 已不存在，无法通过。"));
                resource.setStatus(ResourceStatus.OCCUPIED);
                record.setStatus(ReserveStatus.PASS);
                record.setAuditTime(auditTime);
                reserveDao.saveAll(reserveDao.snapshot());
                resourceDao.saveAll(resourceDao.snapshot());
                return Result.success("审核通过：预约 " + record.getRecordId()
                        + " 已通过，资源 " + resource.getId() + " 已置为「占用」。");
            }

            Validator.requireNonBlank(rejectReason, "驳回原因");
            Validator.requireTextWithoutPipe(rejectReason, "驳回原因");
            record.setStatus(ReserveStatus.REJECT);
            record.setRejectReason(rejectReason.trim());
            record.setAuditTime(auditTime);
            reserveDao.saveAll(reserveDao.snapshot());
            return Result.success("审核驳回：预约 " + record.getRecordId()
                    + " 已驳回，原因「" + record.getRejectReason() + "」，资源状态未变更。");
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

    // ==================== V4.1 高阶 Stream 统计 ====================

    /** 预约状态分布统计：四种状态无论是否为 0 都列出，按状态枚举顺序返回 */
    public Result<Map<String, Long>> statusCount(User operator) {
        try {
            Validator.requireAdmin(operator, "查看预约状态统计");
            Map<String, Long> result = new LinkedHashMap<>();
            for (ReserveStatus status : ReserveStatus.values()) {
                result.put(status.name(), 0L);
            }
            reserveDao.snapshot().stream()
                    .collect(Collectors.groupingBy(
                            record -> record.getStatus().name(), Collectors.counting()))
                    .forEach(result::put);
            return Result.success("预约状态统计完成。", result);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    /**
     * 热门资源排行：只统计已通过（PASS）的预约，按通过次数降序、
     * 次数相同按资源编号升序，取前 topN 名返回。
     */
    public Result<Map<String, Long>> hotResources(User operator, int topN) {
        try {
            Validator.requireAdmin(operator, "查看热门资源排行");
            if (topN <= 0) {
                throw new EmptyParamException("排行条数必须大于 0。");
            }
            Map<String, Long> grouped = reserveDao.snapshot().stream()
                    .filter(record -> record.getStatus() == ReserveStatus.PASS)
                    .collect(Collectors.groupingBy(ReserveRecord::getResourceId, Collectors.counting()));
            Map<String, Long> result = new LinkedHashMap<>();
            grouped.entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                            .thenComparing(Map.Entry.comparingByKey()))
                    .limit(topN)
                    .forEach(entry -> result.put(entry.getKey(), entry.getValue()));
            return Result.success("热门资源排行完成。", result);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // ==================== 内部工具 ====================

    /** 非法状态变更统一文案：说明当前状态、目标状态与拦截原因 */
    private static InvalidReserveStateException invalidTransfer(ReserveRecord record,
                                                                ReserveStatus target, String action) {
        return new InvalidReserveStateException("预约 " + record.getRecordId()
                + " 当前状态为「" + record.getStatus().getLabel() + "」，" + action
                + "（目标状态「" + target.getLabel() + "」），状态机不允许该流转。");
    }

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
     * 冲突校验：同一资源下，PENDING 与 PASS 的预约都算占用本时段，
     * 重叠即冲突。已驳回、已取消的记录不占时段；边界相接不算冲突
     * （8:00-10:00 与 10:00-12:00 可以并存）。
     * excludeRecordId 用于审核时排除记录自身。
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
