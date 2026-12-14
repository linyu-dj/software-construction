package campus.report;

import campus.concurrent.ReportBundle;
import campus.enums.ReserveStatus;
import campus.enums.ResourceStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 统计报表组装（V5.1）。
 * <p>
 * 把四张计数表各适配成一段报表，再按顺序拼成一张总报表。
 * 段落顺序固定：资源状态、资源类型、预约状态、热门资源。
 */
public final class StatisticsReportBuilder {

    private StatisticsReportBuilder() {
    }

    public static Report build(ReportBundle bundle) {
        List<String> rows = new ArrayList<>();
        appendSection(rows, "资源状态分布", bundle.getResourceStatus(), StatisticsReportBuilder::resourceLabel);
        appendSection(rows, "资源类型分布", bundle.getResourceType(), key -> key);
        appendSection(rows, "预约状态分布", bundle.getReserveStatus(), StatisticsReportBuilder::reserveLabel);
        appendSection(rows, "热门资源 Top3", bundle.getHotResources(), key -> key);
        return new PlainReport("校园资源预约系统 · 数据统计报表", rows);
    }

    /** 一段报表 = 段名 + 适配器翻译出来的若干行 */
    private static void appendSection(List<String> rows, String title,
                                      Map<String, Long> counts, Function<String, String> labelOf) {
        CountMapReportAdapter adapter = new CountMapReportAdapter(
                new PlainReport(title, Collections.<String>emptyList()), counts, labelOf);
        rows.add("[" + adapter.title() + "]");
        rows.addAll(adapter.lines());
    }

    private static String resourceLabel(String key) {
        ResourceStatus status = ResourceStatus.parse(key);
        return status == null ? key : status.getLabel();
    }

    private static String reserveLabel(String key) {
        ReserveStatus status = ReserveStatus.parse(key);
        return status == null ? key : status.getLabel();
    }
}
