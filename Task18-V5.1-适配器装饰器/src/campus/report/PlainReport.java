package campus.report;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 最朴素的报表实现（V5.1）：标题 + 一批已拼好的行。
 * <p>
 * 构造时复制一份行列表并只暴露只读视图，装饰器只能在它外面加行，不能改原文。
 */
public class PlainReport implements Report {

    private final String title;
    private final List<String> rows;

    public PlainReport(String title, List<String> rows) {
        this.title = title;
        this.rows = rows == null ? Collections.<String>emptyList()
                : Collections.unmodifiableList(new ArrayList<>(rows));
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public List<String> lines() {
        return rows;
    }
}
