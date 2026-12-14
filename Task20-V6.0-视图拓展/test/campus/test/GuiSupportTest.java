package campus.test;

import campus.common.Roles;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.entity.User;
import campus.enums.ReserveStatus;
import campus.enums.ResourceStatus;
import campus.gui.GuiSupport;
import campus.utils.TimeUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** 图形界面支撑函数测试（V6.0）：列头、行转换、中文标签、驳回说明 */
public class GuiSupportTest {

    private static LocalDateTime base() {
        return LocalDateTime.now().plusDays(3).withHour(9).withMinute(0).withSecond(0).withNano(0);
    }

    public static void runAll(TestRunner runner) {
        runner.run("资源表格列头固定六列", () -> {
            Assert.equals(6, GuiSupport.RESOURCE_COLUMNS.length, "资源列头应为六列");
            Assert.equals("编号", GuiSupport.RESOURCE_COLUMNS[0], "首列应为编号");
            Assert.equals("状态", GuiSupport.RESOURCE_COLUMNS[3], "第四列应为状态");
        });

        runner.run("资源行把状态转成中文标签", () -> {
            List<CampusResource> resources = new ArrayList<>();
            resources.add(new CampusResource("R001", "一号会议室", "教室",
                    ResourceStatus.AVAILABLE, "教学楼 3 层", "主会场"));
            resources.add(new CampusResource("R002", "302 实验室", "实验室",
                    ResourceStatus.OCCUPIED, "实验楼 4 层", ""));

            Object[][] rows = GuiSupport.resourceRows(resources);
            Assert.equals(2, rows.length, "应生成两行");
            Assert.equals("可预约", rows[0][3], "状态列应为中文标签");
            Assert.equals("占用", rows[1][3], "占用状态应为中文标签");
            Assert.equals("主会场", rows[0][5], "描述列应保留原文");
        });

        runner.run("空列表返回零行", () -> {
            Assert.equals(0, GuiSupport.resourceRows(new ArrayList<>()).length, "空资源应为零行");
            Assert.equals(0, GuiSupport.reserveRows(null).length, "null 预约应为零行");
        });

        runner.run("预约行驳回原因优先于备注", () -> {
            List<ReserveRecord> records = new ArrayList<>();
            records.add(new ReserveRecord("B001", "R001", "student", LocalDateTime.now(),
                    base(), base().plusHours(1), ReserveStatus.REJECT, "普通备注", "材料不齐", null));
            records.add(new ReserveRecord("B002", "R001", "student", LocalDateTime.now(),
                    base().plusHours(2), base().plusHours(3), ReserveStatus.PASS, "正常预约"));

            Object[][] rows = GuiSupport.reserveRows(records);
            Assert.equals("驳回：材料不齐", rows[0][6], "驳回行说明应为原因");
            Assert.equals("正常预约", rows[1][6], "通过行说明应为备注");
            Assert.equals(TimeUtil.formatShort(base()), rows[0][3], "开始时间应短格式");
        });

        runner.run("身份展示名按角色区分", () -> {
            User admin = new User("admin", "123456", Roles.ADMIN, "2026-11-13 00:00:00");
            User student = new User("student", "123456", Roles.STUDENT, "2026-11-13 00:00:00");

            Assert.equals("管理员", GuiSupport.describeRole(admin), "管理员角色展示名");
            Assert.equals("学生", GuiSupport.describeRole(student), "学生角色展示名");
            Assert.equals("未登录", GuiSupport.describeRole(null), "空用户应显示未登录");
        });
    }
}
