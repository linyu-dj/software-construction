package campus.report;

import java.util.ArrayList;
import java.util.List;

/**
 * 标题装饰器（V5.1）：在最前面加一行标题与一条分隔线。
 * 被装饰报表原有的行一行不动，只在头部插入。
 */
public class TitleDecorator extends ReportDecorator {

    private final String heading;

    public TitleDecorator(Report inner, String heading) {
        super(inner);
        this.heading = heading;
    }

    @Override
    public String title() {
        return heading == null || heading.trim().isEmpty() ? inner.title() : heading;
    }

    @Override
    public List<String> lines() {
        List<String> result = new ArrayList<>();
        result.add(title());
        result.add(repeat('=', Math.max(12, title().length())));
        result.addAll(inner.lines());
        return result;
    }

    private static String repeat(char ch, int count) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < count; i++) {
            text.append(ch);
        }
        return text.toString();
    }
}
