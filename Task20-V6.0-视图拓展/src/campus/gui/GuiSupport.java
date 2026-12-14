package campus.gui;

import campus.common.Roles;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.entity.User;
import campus.enums.ReserveStatus;
import campus.utils.TimeUtil;

import java.util.List;

/**
 * 图形界面的纯函数支撑（V6.0）。
 * <p>
 * 把「实体列表 → 表格行」的转换从窗口类里抽出来：不创建任何 Swing 组件，
 * 因此可以脱离显示设备做单元测试。列头也在这里定义，控制台视图与图形视图
 * 字段口径一致。
 */
public final class GuiSupport {

    public static final String[] RESOURCE_COLUMNS = {"编号", "名称", "类型", "状态", "位置", "描述"};
    public static final String[] RESERVE_COLUMNS = {"编号", "资源", "申请人", "开始", "结束", "状态", "说明"};

    private GuiSupport() {
    }

    /** 资源列表转表格行：状态列显示中文标签 */
    public static Object[][] resourceRows(List<CampusResource> resources) {
        if (resources == null || resources.isEmpty()) {
            return new Object[0][];
        }
        Object[][] rows = new Object[resources.size()][RESOURCE_COLUMNS.length];
        for (int i = 0; i < resources.size(); i++) {
            CampusResource resource = resources.get(i);
            rows[i][0] = resource.getId();
            rows[i][1] = resource.getName();
            rows[i][2] = resource.getType();
            rows[i][3] = resource.getStatus().getLabel();
            rows[i][4] = resource.getLocation();
            rows[i][5] = resource.getDescription();
        }
        return rows;
    }

    /** 预约列表转表格行：驳回记录优先显示驳回原因，其余显示备注 */
    public static Object[][] reserveRows(List<ReserveRecord> records) {
        if (records == null || records.isEmpty()) {
            return new Object[0][];
        }
        Object[][] rows = new Object[records.size()][RESERVE_COLUMNS.length];
        for (int i = 0; i < records.size(); i++) {
            ReserveRecord record = records.get(i);
            rows[i][0] = record.getRecordId();
            rows[i][1] = record.getResourceId();
            rows[i][2] = record.getApplicantUsername();
            rows[i][3] = TimeUtil.formatShort(record.getReserveStartTime());
            rows[i][4] = TimeUtil.formatShort(record.getReserveEndTime());
            rows[i][5] = record.getStatus().getLabel();
            rows[i][6] = describeReserve(record);
        }
        return rows;
    }

    /** 身份展示名，供标题栏使用 */
    public static String describeRole(User user) {
        if (user == null) {
            return "未登录";
        }
        return Roles.ADMIN.equals(user.getRole()) ? "管理员" : "学生";
    }

    private static String describeReserve(ReserveRecord record) {
        if (record.getStatus() == ReserveStatus.REJECT && record.getRejectReason() != null
                && !record.getRejectReason().trim().isEmpty()) {
            return "驳回：" + record.getRejectReason();
        }
        return record.getRemark() == null ? "" : record.getRemark();
    }
}
