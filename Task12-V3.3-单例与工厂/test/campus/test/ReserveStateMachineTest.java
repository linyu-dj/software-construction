package campus.test;

import campus.common.Result;
import campus.common.Roles;
import campus.dao.ReserveRecordDao;
import campus.dao.ResourceDao;

import java.util.ArrayList;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.entity.ReserveStatus;
import campus.entity.ResourceStatus;
import campus.entity.User;
import campus.service.ReserveRecordService;
import campus.utils.TimeUtil;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 预约状态机单元测试（V3.2）。
 * <p>
 * 只测「状态能不能这么变」这一条主线：合法边放行，非法边拦截，
 * 驳回原因与审核时间是否按规则回填，资源占用与释放是否跟着状态走。
 */
public class ReserveStateMachineTest {

    /** 单例 DAO 在用例之间共享，每条用例开始前清空预约与资源两份内存集合 */
    private static ReserveRecordDao freshReserveDao() {
        ReserveRecordDao dao = ReserveRecordDao.getInstance();
        dao.replaceAll(new ArrayList<>());
        resourceStore();
        return dao;
    }

    /** 空预约 + 标准资源（R001 可预约、R002 占用），返回唯一预约业务入口 */
    private static ReserveRecordService service() {
        freshReserveDao();
        resourceStore();
        return ReserveRecordService.getInstance();
    }


    private static User admin() {
        return new User("admin", "123456", Roles.ADMIN, "2026-11-13 00:00:00");
    }

    private static User student() {
        return new User("student", "123456", Roles.STUDENT, "2026-11-13 00:00:00");
    }

    private static User anotherStudent() {
        return new User("other", "123456", Roles.STUDENT, "2026-11-13 00:00:00");
    }

    private static ResourceDao resourceStore() {
        ResourceDao store = ResourceDao.getInstance();
        store.replaceAll(new ArrayList<>());
        store.add(new CampusResource("R001", "一号会议室", "教室",
                ResourceStatus.AVAILABLE, "教学楼 3 层", ""));
        store.add(new CampusResource("R002", "302 实验室", "实验室",
                ResourceStatus.OCCUPIED, "实验楼 4 层", ""));
        return store;
    }

    private static LocalDateTime base() {
        return LocalDateTime.now().plusDays(6).withHour(9).withMinute(0).withSecond(0).withNano(0);
    }

    /** 提交一条基准时段的预约，返回记录的编号 */
    private static String submitOne(ReserveRecordService service) {
        Result<ReserveRecord> result = service.submit(student(), "R001",
                TimeUtil.format(base()), TimeUtil.format(base().plusHours(1)), "状态机用例");
        return result.getData().getRecordId();
    }

    public static void runAll(TestRunner runner) {
        runner.run("状态机只有四条合法边", () -> {
            Assert.isTrue(ReserveStatus.PENDING.canTransferTo(ReserveStatus.PASS), "待审核可通过");
            Assert.isTrue(ReserveStatus.PENDING.canTransferTo(ReserveStatus.REJECT), "待审核可驳回");
            Assert.isTrue(ReserveStatus.PENDING.canTransferTo(ReserveStatus.CANCEL), "待审核可取消");
            Assert.isTrue(ReserveStatus.PASS.canTransferTo(ReserveStatus.CANCEL), "已通过可取消");
            Assert.isFalse(ReserveStatus.PASS.canTransferTo(ReserveStatus.REJECT), "已通过不可驳回");
            Assert.isFalse(ReserveStatus.PASS.canTransferTo(ReserveStatus.PASS), "不可重复通过");
            Assert.isFalse(ReserveStatus.REJECT.canTransferTo(ReserveStatus.CANCEL), "已驳回不可取消");
            Assert.isFalse(ReserveStatus.CANCEL.canTransferTo(ReserveStatus.PENDING), "已取消不可回退");
        });

        runner.run("审核通过回填审核时间", () -> {
            ReserveRecordDao reserveStore = freshReserveDao();
            ReserveRecordService service = ReserveRecordService.getInstance();
            String id = submitOne(service);

            Assert.isTrue(service.audit(admin(), id, true, "").isSuccess(), "通过应成功");
            ReserveRecord record = reserveStore.findById(id)
                    .orElseThrow(() -> new IllegalStateException("测试数据缺少 " + id));
            Assert.equals("PASS", record.getStatus().name(), "状态应为已通过");
            Assert.isTrue(record.getAuditTime() != null, "审核时间应被回填");
        });

        runner.run("驳回回填原因与审核时间且不动资源", () -> {
            ReserveRecordDao reserveStore = freshReserveDao();
            ResourceDao resources = resourceStore();
            ReserveRecordService service = ReserveRecordService.getInstance();
            String id = submitOne(service);

            Result<Void> result = service.audit(admin(), id, false, "材料不齐");
            Assert.isTrue(result.isSuccess(), "驳回应成功");
            ReserveRecord record = reserveStore.findById(id)
                    .orElseThrow(() -> new IllegalStateException("测试数据缺少 " + id));
            Assert.equals("REJECT", record.getStatus().name(), "状态应为已驳回");
            Assert.equals("材料不齐", record.getRejectReason(), "驳回原因应写入记录");
            Assert.isTrue(record.getAuditTime() != null, "审核时间应被回填");
            Assert.equals("AVAILABLE", resources.findById("R001")
                    .orElseThrow(() -> new IllegalStateException("测试数据缺少 R001"))
                    .getStatus().name(), "资源状态不应变化");
        });

        runner.run("驳回不填原因被拒绝", () -> {
            ReserveRecordService service = service();
            String id = submitOne(service);

            Result<Void> result = service.audit(admin(), id, false, "  ");
            Assert.isFalse(result.isSuccess(), "空原因应被拒绝");
            Assert.contains("驳回原因不能为空", result.getMsg(), "提示应说明原因必填");
        });

        runner.run("已通过不能再驳回", () -> {
            ReserveRecordDao reserveStore = freshReserveDao();
            ReserveRecordService service = ReserveRecordService.getInstance();
            String id = submitOne(service);
            service.audit(admin(), id, true, "");

            Result<Void> rejectAgain = service.audit(admin(), id, false, "想撤回");
            Assert.isFalse(rejectAgain.isSuccess(), "已通过不应再能驳回");
            Assert.contains("状态机不允许", rejectAgain.getMsg(), "提示应说明状态机拦截");
        });

        runner.run("已取消不能二次取消", () -> {
            ReserveRecordDao reserveStore = freshReserveDao();
            ReserveRecordService service = ReserveRecordService.getInstance();
            String id = submitOne(service);
            service.cancel(student(), id);

            Result<Void> again = service.cancel(student(), id);
            Assert.isFalse(again.isSuccess(), "已取消不应再能取消");
            Assert.contains("状态机不允许", again.getMsg(), "提示应说明状态机拦截");
        });

        runner.run("资源被占用后禁止新预约", () -> {
            ReserveRecordDao reserveStore = freshReserveDao();
            ResourceDao resources = resourceStore();
            ReserveRecordService service = ReserveRecordService.getInstance();
            String id = submitOne(service);
            service.audit(admin(), id, true, "");

            Result<ReserveRecord> second = service.submit(anotherStudent(), "R001",
                    TimeUtil.format(base().plusHours(3)), TimeUtil.format(base().plusHours(4)), "占满后提交");
            Assert.isFalse(second.isSuccess(), "资源占用后应不可预约");
            Assert.contains("不可预约", second.getMsg(), "提示应说明资源不可预约");
        });

        runner.run("已驳回的时段可被他人再次预约", () -> {
            ReserveRecordDao reserveStore = freshReserveDao();
            ReserveRecordService service = ReserveRecordService.getInstance();
            String id = submitOne(service);
            service.audit(admin(), id, false, "换个时间");

            Result<ReserveRecord> second = service.submit(anotherStudent(), "R001",
                    TimeUtil.format(base()), TimeUtil.format(base().plusHours(1)), "同一时段重约");
            Assert.isTrue(second.isSuccess(), "已驳回的时段不占资源，应可重约");
        });

        runner.run("待审核列表只含待审核记录", () -> {
            ReserveRecordDao reserveStore = freshReserveDao();
            ReserveRecordService service = ReserveRecordService.getInstance();
            String first = submitOne(service);
            service.submit(anotherStudent(), "R001",
                    TimeUtil.format(base().plusHours(4)), TimeUtil.format(base().plusHours(5)), "第二条");
            service.audit(admin(), first, true, "");

            Result<List<ReserveRecord>> pending = service.listPending(admin());
            Assert.equals(1, pending.getData().size(), "待审核应只剩 1 条");
            Assert.equals("PENDING", pending.getData().get(0).getStatus().name(), "列表内状态应为待审核");
        });
    }
}
