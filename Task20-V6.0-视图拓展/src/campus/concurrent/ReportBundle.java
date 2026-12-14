package campus.concurrent;

import java.util.Collections;
import java.util.Map;

/**
 * 异步统计结果包（V5.0）。
 * <p>
 * 把四块报表装在一个不可变对象里，成功与否、失败提示、并发耗时一并带出，
 * 视图只负责打印，不再逐个 Future 拼装。
 */
public class ReportBundle {

    private final boolean success;
    private final String msg;
    private final Map<String, Long> resourceStatus;
    private final Map<String, Long> resourceType;
    private final Map<String, Long> reserveStatus;
    private final Map<String, Long> hotResources;
    private final long costMillis;

    ReportBundle(boolean success, String msg,
                 Map<String, Long> resourceStatus, Map<String, Long> resourceType,
                 Map<String, Long> reserveStatus, Map<String, Long> hotResources,
                 long costMillis) {
        this.success = success;
        this.msg = msg;
        this.resourceStatus = immutable(resourceStatus);
        this.resourceType = immutable(resourceType);
        this.reserveStatus = immutable(reserveStatus);
        this.hotResources = immutable(hotResources);
        this.costMillis = costMillis;
    }

    private static Map<String, Long> immutable(Map<String, Long> source) {
        return source == null ? Collections.<String, Long>emptyMap()
                : Collections.unmodifiableMap(source);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMsg() {
        return msg;
    }

    public Map<String, Long> getResourceStatus() {
        return resourceStatus;
    }

    public Map<String, Long> getResourceType() {
        return resourceType;
    }

    public Map<String, Long> getReserveStatus() {
        return reserveStatus;
    }

    public Map<String, Long> getHotResources() {
        return hotResources;
    }

    public long getCostMillis() {
        return costMillis;
    }
}
