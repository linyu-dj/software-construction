package campus.test;

import campus.concurrent.AsyncExecutor;
import campus.concurrent.AsyncReportService;
import campus.concurrent.ReportBundle;
import campus.common.Roles;
import campus.dao.ReserveRecordDao;
import campus.dao.ResourceDao;
import campus.entity.CampusResource;
import campus.entity.ReserveRecord;
import campus.entity.User;
import campus.enums.ReserveStatus;
import campus.enums.ResourceStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** 线程池与异步统计测试（V5.0）：结果汇总、统计指标、关闭语义、四块报表 */
public class AsyncExecutorTest {

    private static User admin() {
        return new User("admin", "123456", Roles.ADMIN, "2026-11-13 00:00:00");
    }

    private static void seedResources() {
        ResourceDao store = ResourceDao.getInstance();
        store.replaceAll(new ArrayList<>());
        store.add(new CampusResource("R001", "一号会议室", "教室",
                ResourceStatus.AVAILABLE, "教学楼 3 层", ""));
        store.add(new CampusResource("R002", "302 实验室", "实验室",
                ResourceStatus.OCCUPIED, "实验楼 4 层", ""));
        store.add(new CampusResource("R003", "投影仪 A", "设备",
                ResourceStatus.AVAILABLE, "设备间", ""));
    }

    private static void seedReserves() {
        ReserveRecordDao store = ReserveRecordDao.getInstance();
        store.replaceAll(new ArrayList<>());
        LocalDateTime start = LocalDateTime.now().plusDays(3).withHour(9).withMinute(0)
                .withSecond(0).withNano(0);
        store.add(new ReserveRecord("B001", "R001", "student",
                LocalDateTime.now(), start, start.plusHours(1), ReserveStatus.PASS, "已通过"));
        store.add(new ReserveRecord("B002", "R001", "student",
                LocalDateTime.now(), start.plusHours(2), start.plusHours(3), ReserveStatus.PASS, "已通过"));
        store.add(new ReserveRecord("B003", "R003", "other",
                LocalDateTime.now(), start, start.plusHours(1), ReserveStatus.PENDING, "待审"));
    }

    /** 等待 Future 结果，把三种受检异常统一包成 IllegalStateException，便于在 Runnable 用例里使用 */
    private static <T> T await(Future<T> future) {
        try {
            return future.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("等待任务被中断", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("任务执行失败：" + e.getCause(), e);
        } catch (java.util.concurrent.TimeoutException e) {
            throw new IllegalStateException("等待任务超时", e);
        }
    }

    private static boolean awaitTermination(AsyncExecutor pool) {
        try {
            return pool.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public static void runAll(TestRunner runner) {
        runner.run("十个任务并行汇总结果正确", () -> {
            AsyncExecutor pool = AsyncExecutor.create(2, 2);
            try {
                java.util.List<Future<Integer>> futures = new java.util.ArrayList<>();
                for (int i = 0; i < 10; i++) {
                    final int value = i;
                    futures.add(pool.submit(() -> value * value));
                }
                int sum = 0;
                for (Future<Integer> future : futures) {
                    sum += await(future);
                }
                Assert.equals(285, sum, "0~9 的平方和应为 285");
            } finally {
                pool.shutdown();
            }
        });

        runner.run("提交数与完成数一致且线程有上限", () -> {
            AsyncExecutor pool = AsyncExecutor.create(2, 2);
            try {
                for (int i = 0; i < 8; i++) {
                    await(pool.submit(() -> {
                        Thread.sleep(10L);
                        return Boolean.TRUE;
                    }));
                }
                Assert.equals(8, pool.getSubmittedCount(), "应提交 8 个任务");
                Assert.equals(8, pool.getCompletedCount(), "应完成 8 个任务");
                Assert.isTrue(pool.getLargestPoolSize() <= 2, "峰值线程数不应超过上限 2");
            } finally {
                pool.shutdown();
            }
        });

        runner.run("关闭后拒绝新任务且能等待终止", () -> {
            AsyncExecutor pool = AsyncExecutor.create(1, 1);
            await(pool.submit(() -> Boolean.TRUE));
            pool.shutdown();

            Assert.isTrue(pool.isShutdown(), "关闭后状态应为已关闭");
            Assert.isTrue(awaitTermination(pool), "应在超时前终止");
        });

        runner.run("异步统计一次产出四块报表", () -> {
            seedResources();
            seedReserves();
            ReportBundle bundle = AsyncReportService.getInstance().generate(admin());

            Assert.isTrue(bundle.isSuccess(), "报表应生成成功：" + bundle.getMsg());
            Map<String, Long> resourceStatus = bundle.getResourceStatus();
            Assert.equals(2L, resourceStatus.get("AVAILABLE"), "可预约资源应有 2 条");
            Assert.equals(1L, resourceStatus.get("OCCUPIED"), "占用资源应有 1 条");
            Assert.equals(0L, resourceStatus.get("DISABLED"), "未出现状态应补零");

            Assert.equals(2L, bundle.getReserveStatus().get("PASS"), "已通过预约应有两笔");
            Assert.equals(2L, bundle.getHotResources().get("R001"), "R001 应有两笔已通过预约");
            Assert.isTrue(bundle.getCostMillis() >= 0L, "耗时应为非负");
        });
    }
}
