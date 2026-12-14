package campus.report;

import java.util.List;

/**
 * 导出目标接口（V5.1）。
 * <p>
 * 与 Report 分开定义：报表负责「有什么」，导出目标负责「写到哪」。
 * 同一张报表可以写到文件、控制台或内存，只要实现这个接口。
 */
public interface ExportTarget {

    /** 把若干行写入目标，返回实际写入的行数 */
    int write(String fileName, List<String> lines);
}
