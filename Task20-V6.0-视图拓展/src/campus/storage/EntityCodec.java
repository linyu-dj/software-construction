package campus.storage;

import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.entity.User;
import campus.enums.ReserveStatus;
import campus.enums.ResourceStatus;
import campus.utils.TimeUtil;

import java.time.LocalDateTime;
import java.util.regex.Pattern;

/**
 * 实体与快照文本行的编解码（V5.2）。
 * <p>
 * 快照里的每一行就是一条记录，字段用竖线分隔，与主数据文件保持同一套口径：
 * 用户四列、资源六列、预约十列。解析不出来返回 null，由调用方过滤。
 */
public final class EntityCodec {

    private static final String SEPARATOR = "|";
    private static final Pattern SPLIT = Pattern.compile(Pattern.quote(SEPARATOR));

    private EntityCodec() {
    }

    public static String formatUser(User user) {
        return String.join(SEPARATOR, user.getUsername(), user.getPassword(),
                user.getRole(), user.getRegisterTime());
    }

    public static User parseUser(String line) {
        String[] parts = split(line, 4);
        if (parts == null) {
            return null;
        }
        return new User(parts[0], parts[1], parts[2], parts[3]);
    }

    public static String formatResource(CampusResource resource) {
        return String.join(SEPARATOR, resource.getId(), resource.getName(), resource.getType(),
                resource.getStatus().name(), resource.getLocation(), resource.getDescription());
    }

    public static CampusResource parseResource(String line) {
        String[] parts = split(line, 6);
        if (parts == null) {
            return null;
        }
        ResourceStatus status = ResourceStatus.parse(parts[3]);
        if (status == null) {
            return null;
        }
        return new CampusResource(parts[0], parts[1], parts[2], status, parts[4], parts[5]);
    }

    public static String formatReserve(ReserveRecord record) {
        return String.join(SEPARATOR, record.getRecordId(), record.getResourceId(),
                record.getApplicantUsername(), TimeUtil.format(record.getApplyTime()),
                TimeUtil.format(record.getReserveStartTime()), TimeUtil.format(record.getReserveEndTime()),
                record.getStatus().name(), nullToEmpty(record.getRemark()),
                nullToEmpty(record.getRejectReason()),
                record.getAuditTime() == null ? "" : TimeUtil.format(record.getAuditTime()));
    }

    public static ReserveRecord parseReserve(String line) {
        String[] parts = split(line, 10);
        if (parts == null) {
            return null;
        }
        ReserveStatus status = ReserveStatus.parse(parts[6]);
        LocalDateTime applyTime = TimeUtil.parse(parts[3]);
        LocalDateTime startTime = TimeUtil.parse(parts[4]);
        LocalDateTime endTime = TimeUtil.parse(parts[5]);
        if (status == null || applyTime == null || startTime == null || endTime == null) {
            return null;
        }
        LocalDateTime auditTime = parts[9].trim().isEmpty() ? null : TimeUtil.parse(parts[9]);
        return new ReserveRecord(parts[0], parts[1], parts[2], applyTime, startTime, endTime,
                status, parts[7], parts[8], auditTime);
    }

    private static String[] split(String line, int expected) {
        if (line == null || line.trim().isEmpty()) {
            return null;
        }
        String[] parts = SPLIT.split(line.trim(), -1);
        return parts.length < expected ? null : parts;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
