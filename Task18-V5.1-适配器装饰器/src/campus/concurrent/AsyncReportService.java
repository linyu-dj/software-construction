package campus.concurrent;

import campus.common.Result;
import campus.entity.User;
import campus.service.ReserveRecordService;
import campus.service.ResourceService;

import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 异步统计编排（V5.0）。
 * <p>
 * 四块报表之间没有依赖，串行执行是四次独立的遍历。这里把它们拆成四个任务
 * 交给线程池并行跑，主线程只负责汇总与计时，把「并发」用在该用的地方。
 * <p>
 * 线程安全说明：四个任务都只读各自 DAO 的快照副本，不修改内存集合，
 * 因此并行读取不会互相影响；任何一块失败都会让整个报表标记为失败，
 * 但其余块的结果仍然保留，便于排错。
 */
public final class AsyncReportService {

    private static final AsyncReportService INSTANCE = new AsyncReportService();
    private static final long WAIT_SECONDS = 5L;
    private static final int HOT_TOP_N = 3;

    private AsyncReportService() {
    }

    public static AsyncReportService getInstance() {
        return INSTANCE;
    }

    /** 并行生成四块报表；任何一块抛异常或超时，整体返回失败并带上原因 */
    public ReportBundle generate(User operator) {
        long start = System.currentTimeMillis();
        AsyncExecutor pool = AsyncExecutor.getInstance();

        Future<Result<Map<String, Long>>> resourceStatus =
                pool.submit(() -> ResourceService.getInstance().statusCount(operator));
        Future<Result<Map<String, Long>>> resourceType =
                pool.submit(() -> ResourceService.getInstance().typeCount(operator));
        Future<Result<Map<String, Long>>> reserveStatus =
                pool.submit(() -> ReserveRecordService.getInstance().statusCount(operator));
        Future<Result<Map<String, Long>>> hot =
                pool.submit(() -> ReserveRecordService.getInstance().hotResources(operator, HOT_TOP_N));

        try {
            Result<Map<String, Long>> r1 = resourceStatus.get(WAIT_SECONDS, TimeUnit.SECONDS);
            Result<Map<String, Long>> r2 = resourceType.get(WAIT_SECONDS, TimeUnit.SECONDS);
            Result<Map<String, Long>> r3 = reserveStatus.get(WAIT_SECONDS, TimeUnit.SECONDS);
            Result<Map<String, Long>> r4 = hot.get(WAIT_SECONDS, TimeUnit.SECONDS);

            String failure = firstFailure(r1, r2, r3, r4);
            long cost = System.currentTimeMillis() - start;
            if (failure != null) {
                return new ReportBundle(false, failure, null, null, null, null, cost);
            }
            return new ReportBundle(true, "异步统计完成。",
                    r1.getData(), r2.getData(), r3.getData(), r4.getData(), cost);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return failed("统计任务被中断。", start);
        } catch (ExecutionException e) {
            return failed("统计任务执行失败：" + rootMessage(e), start);
        } catch (TimeoutException e) {
            return failed("统计任务超时（超过 " + WAIT_SECONDS + " 秒）。", start);
        }
    }

    /** 四块里第一块失败的提示；全成功返回 null */
    private static String firstFailure(Result<?>... results) {
        for (Result<?> result : results) {
            if (!result.isSuccess()) {
                return result.getMsg();
            }
        }
        return null;
    }

    private static ReportBundle failed(String msg, long start) {
        return new ReportBundle(false, msg, null, null, null, null,
                System.currentTimeMillis() - start);
    }

    private static String rootMessage(ExecutionException e) {
        Throwable cause = e.getCause();
        return cause == null ? e.getMessage() : cause.getMessage();
    }
}
