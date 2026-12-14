package campus.log;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 操作日志写入器（V4.2）。
 * <p>
 * 职责只有一件：把一行格式化好的记录追加到 operation_log.txt。
 * 它不知道哪些方法要记日志，也不管操作人从哪来——那是代理和注解的事。
 * <p>
 * 日志格式（字段间用空格管竖线竖线分隔，便于肉眼阅读与后续切分）：
 * 时间 | 操作 | 操作人 | 结果 | 耗时 | 说明
 * <p>
 * 失败策略：写日志本身失败不能中断业务，因此这里捕获 IO 异常后只打一行警告，
 * 不向调用方抛出。日志是旁路信息，不能反过来成为系统故障源。
 */
public class OperationLogger {

    /** 日志文件名，位于程序运行目录 */
    public static final String LOG_FILE = "operation_log.txt";

    /** 日志里统一使用的时间格式，精确到秒 */
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 字段分隔符 */
    private static final String SEPARATOR = " | ";

    /** 饿汉式单例：整个进程只有一个写入入口 */
    private static final OperationLogger INSTANCE = new OperationLogger();

    private OperationLogger() {
        // 单例，不允许外部 new
    }

    public static OperationLogger getInstance() {
        return INSTANCE;
    }

    /**
     * 写一条操作日志。
     *
     * @param action   操作名称，来自注解的 value
     * @param operator 操作人账号，取不到时传「游客」
     * @param success  业务是否成功
     * @param cost     耗时毫秒；不记录耗时时传 -1
     * @param detail   结果说明，成功时写业务提示，失败时写异常原因
     */
    public void log(String action, String operator, boolean success, long cost, String detail) {
        StringBuilder line = new StringBuilder();
        line.append(LocalDateTime.now().format(TIME_FORMAT)).append(SEPARATOR)
                .append(clean(action)).append(SEPARATOR)
                .append(clean(operator)).append(SEPARATOR)
                .append(success ? "成功" : "失败").append(SEPARATOR)
                .append(cost < 0 ? "-" : cost + "ms").append(SEPARATOR)
                .append(clean(detail));
        appendLine(line.toString());
    }

    /** 追加一行到文件，写失败只在控制台警告，不影响业务流程 */
    private void appendLine(String line) {
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(LOG_FILE, true), StandardCharsets.UTF_8))) {
            writer.write(line);
            writer.newLine();
        } catch (IOException e) {
            System.err.println("[日志] 写入 " + LOG_FILE + " 失败：" + e.getMessage());
        }
    }

    /** 空值统一显示为短横线；把内容里的竖线换成斜线，避免切分时多出一列 */
    private static String clean(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "-";
        }
        return value.trim().replace('|', '/').replace('\n', ' ');
    }
}
