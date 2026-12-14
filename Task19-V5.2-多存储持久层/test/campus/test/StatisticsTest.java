package campus.test;

import campus.common.Result;
import campus.common.Roles;
import campus.dao.ReserveRecordDao;
import campus.dao.ResourceDao;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.entity.User;
import campus.enums.ReserveStatus;
import campus.enums.ResourceStatus;
import campus.service.ReserveRecordService;
import campus.service.ResourceService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** V4.1 高阶 Stream 统计单元测试：分组计数、排行排序与权限拦截 */
public class StatisticsTest {

    private static User admin() {
        return new User("admin", "123456", Roles.ADMIN, "2026-11-13 00:00:00");
    }

    private static User student() {
        return new User("student", "123456", Roles.STUDENT, "2026-11-13 00:00:00");
    }

    private static ResourceDao seededResourceStore() {
        ResourceDao store = ResourceDao.getInstance();
        store.replaceAll(new ArrayList<>());
        store.add(new CampusResource("R001", "一号会议室", "教室",
                ResourceStatus.AVAILABLE, "教学楼 3 层", "可容纳 30 人"));
        store.add(new CampusResource("R002", "302 实验室", "实验室",
                ResourceStatus.OCCUPIED, "实验楼 4 层", "需提前预约"));
        store.add(new CampusResource("R003", "投影仪 A", "教室",
                ResourceStatus.AVAILABLE, "器材室", "借用需登记"));
        return store;
    }

    private static ReserveRecordDao seededReserveStore() {
        ReserveRecordDao store = ReserveRecordDao.getInstance();
        store.replaceAll(new ArrayList<>());
        LocalDateTime base = LocalDateTime.now().plusDays(2);
        store.add(record("B001", "R001", ReserveStatus.PASS, base));
        store.add(record("B002", "R001", ReserveStatus.PASS, base.plusHours(3)));
        store.add(record("B003", "R002", ReserveStatus.PASS, base));
        store.add(record("B004", "R003", ReserveStatus.PENDING, base));
        store.add(record("B005", "R001", ReserveStatus.REJECT, base.plusHours(5)));
        return store;
    }

    private static ReserveRecord record(String recordId, String resourceId,
                                        ReserveStatus status, LocalDateTime start) {
        return new ReserveRecord(recordId, resourceId, "student", LocalDateTime.now(),
                start, start.plusHours(2), status, "");
    }

    public static void runAll(TestRunner runner) {
        runner.run("资源状态分布计数且补零", () -> {
            seededResourceStore();
            ResourceService service = ResourceService.getInstance();
            Result<Map<String, Long>> result = service.statusCount(admin());

            Assert.isTrue(result.isSuccess(), "管理员查看状态统计应成功");
            Map<String, Long> counts = result.getData();
            Assert.equals(2L, counts.get("AVAILABLE"), "可预约应为 2 条");
            Assert.equals(1L, counts.get("OCCUPIED"), "占用应为 1 条");
            Assert.equals(0L, counts.get("DISABLED"), "停用应为 0 条并补出");
        });

        runner.run("资源类型分布按类型分组计数", () -> {
            seededResourceStore();
            ResourceService service = ResourceService.getInstance();
            Result<Map<String, Long>> result = service.typeCount(admin());

            Assert.isTrue(result.isSuccess(), "管理员查看类型统计应成功");
            Map<String, Long> counts = result.getData();
            Assert.equals(2L, counts.get("教室"), "教室应为 2 条");
            Assert.equals(1L, counts.get("实验室"), "实验室应为 1 条");
        });

        runner.run("预约状态分布计数且补零", () -> {
            seededReserveStore();
            ReserveRecordService service = ReserveRecordService.getInstance();
            Result<Map<String, Long>> result = service.statusCount(admin());

            Assert.isTrue(result.isSuccess(), "管理员查看预约状态统计应成功");
            Map<String, Long> counts = result.getData();
            Assert.equals(3L, counts.get("PASS"), "已通过应为 3 条");
            Assert.equals(1L, counts.get("PENDING"), "待审核应为 1 条");
            Assert.equals(1L, counts.get("REJECT"), "已驳回应为 1 条");
            Assert.equals(0L, counts.get("CANCEL"), "已取消应为 0 条并补出");
        });

        runner.run("热门资源按通过次数降序取前 N", () -> {
            seededReserveStore();
            ReserveRecordService service = ReserveRecordService.getInstance();
            Result<Map<String, Long>> result = service.hotResources(admin(), 2);

            Assert.isTrue(result.isSuccess(), "热门排行应成功");
            List<Map.Entry<String, Long>> ranking = new ArrayList<>(result.getData().entrySet());
            Assert.equals(2, ranking.size(), "Top2 应返回两条");
            Assert.equals("R001", ranking.get(0).getKey(), "次数最多的应为 R001");
            Assert.equals(2L, ranking.get(0).getValue(), "R001 应通过 2 次");
            Assert.equals("R002", ranking.get(1).getKey(), "第二名为 R002");
        });

        runner.run("学生无权查看资源统计", () -> {
            seededResourceStore();
            ResourceService service = ResourceService.getInstance();
            Result<Map<String, Long>> result = service.statusCount(student());

            Assert.isFalse(result.isSuccess(), "学生查看资源统计应失败");
            Assert.contains("仅管理员可用", result.getMsg(), "提示应说明权限");
        });

        runner.run("排行条数非法被拒绝", () -> {
            seededReserveStore();
            ReserveRecordService service = ReserveRecordService.getInstance();
            Result<Map<String, Long>> result = service.hotResources(admin(), 0);

            Assert.isFalse(result.isSuccess(), "TopN 为 0 应失败");
            Assert.contains("排行条数必须大于 0", result.getMsg(), "提示应说明条数非法");
        });
    }
}
