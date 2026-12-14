package campus.concurrent;

import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 异步执行器（V5.0）。
 * <p>
 * 用一个受控的 ThreadPoolExecutor 统一承接后台任务：核心 2 线程、峰值 4 线程、
 * 队列容量 32、满了由提交线程自己跑（CallerRunsPolicy），避免任务被静默丢弃。
 * <p>
 * 统计口径：提交数、完成数、活跃线程数、池内最大线程数全部用原子量或线程池自带指标，
 * 供界面展示与测试断言；不对外暴露 ThreadPoolExecutor 本身，防止调用方改配置。
 */
public final class AsyncExecutor {

    private static final int DEFAULT_CORE = 2;
    private static final int DEFAULT_MAX = 4;
    private static final int QUEUE_CAPACITY = 32;
    private static final long KEEP_ALIVE_SECONDS = 60L;

    private static final AsyncExecutor INSTANCE = new AsyncExecutor(DEFAULT_CORE, DEFAULT_MAX);

    private final ThreadPoolExecutor pool;
    private final AtomicInteger submittedCount = new AtomicInteger();
    private final AtomicInteger completedCount = new AtomicInteger();

    private AsyncExecutor(int coreSize, int maxSize) {
        this.pool = new ThreadPoolExecutor(coreSize, maxSize, KEEP_ALIVE_SECONDS, TimeUnit.SECONDS,
                new LinkedBlockingQueue<Runnable>(QUEUE_CAPACITY),
                new NamedThreadFactory(),
                new ThreadPoolExecutor.CallerRunsPolicy());
    }

    /** 全局共享的执行器：界面上的异步操作都走它 */
    public static AsyncExecutor getInstance() {
        return INSTANCE;
    }

    /** 创建独立执行器，专供测试隔离使用 */
    public static AsyncExecutor create(int coreSize, int maxSize) {
        return new AsyncExecutor(coreSize, maxSize);
    }

    /** 提交一个有返回值的任务，提交数与完成数由此处统一计数 */
    public <T> Future<T> submit(final Callable<T> task) {
        submittedCount.incrementAndGet();
        return pool.submit(new Callable<T>() {
            @Override
            public T call() throws Exception {
                try {
                    return task.call();
                } finally {
                    completedCount.incrementAndGet();
                }
            }
        });
    }

    public void shutdown() {
        pool.shutdown();
    }

    public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        return pool.awaitTermination(timeout, unit);
    }

    public boolean isShutdown() {
        return pool.isShutdown();
    }

    public int getSubmittedCount() {
        return submittedCount.get();
    }

    public int getCompletedCount() {
        return completedCount.get();
    }

    public int getActiveCount() {
        return pool.getActiveCount();
    }

    public int getPoolSize() {
        return pool.getPoolSize();
    }

    public int getLargestPoolSize() {
        return pool.getLargestPoolSize();
    }

    /** 线程命名工厂：名字里带序号，日志与线程转储里能分清是哪条工作线程 */
    private static final class NamedThreadFactory implements ThreadFactory {

        private final AtomicInteger sequence = new AtomicInteger();

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "async-worker-" + sequence.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        }
    }
}
