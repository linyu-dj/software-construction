package campus.report;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 计数表到报表的适配器（V5.1，对象适配器）。
 * <p>
 * 统计方法的返回值是 Map&lt;String, Long&gt;，报表需要的是「一行一条」的文本，
 * 两者接口不兼容。适配器持有一个 Map，把它翻译成「标签,条数」的行，
 * 从而让 Map 也能直接进入装饰器与导出流程。
 */
public class CountMapReportAdapter implements Report {

    private final Report target;
    private final Map<String, Long> counts;
    private final Function<String, String> labelOf;

    /**
     * @param target  被适配的目标报表对象，负责标题与各段落顺序
     * @param counts  待翻译的计数表
     * @param labelOf 键到展示名的转换函数，例如把 AVAILABLE 变成「可预约」
     */
    public CountMapReportAdapter(Report target, Map<String, Long> counts,
                               Function<String, String> labelOf) {
        this.target = target;
        this.counts = counts;
        this.labelOf = labelOf;
    }

    @Override
    public String title() {
        return target.title();
    }

    /** 把计数表逐条翻译成「展示名,条数」；空表给一行「暂无可统计数据」 */
    @Override
    public List<String> lines() {
        List<String> result = new ArrayList<>();
        if (counts == null || counts.isEmpty()) {
            result.add("暂无可统计数据");
            return result;
        }
        for (Map.Entry<String, Long> entry : counts.entrySet()) {
            String label = labelOf == null ? entry.getKey() : labelOf.apply(entry.getKey());
            result.add(label + "," + entry.getValue());
        }
        return result;
    }
}
