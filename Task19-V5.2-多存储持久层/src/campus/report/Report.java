package campus.report;

import java.util.List;

/**
 * 报表契约（V5.1）。
 * <p>
 * 只描述「一张报表能给出什么」：标题与若干行文本。装饰器、适配器、导出目标
 * 全部围绕这个接口工作，谁都不要认识具体的统计结构。
 */
public interface Report {

    /** 报表标题，用于装饰与文件名之外的展示 */
    String title();

    /** 报表正文行，按自上而下顺序返回只读列表 */
    List<String> lines();
}
