package campus.report;

import java.util.ArrayList;
import java.util.List;

/**
 * 边框装饰器（V5.1）：在整张报表上下各加一条横线。
 * 它不关心里面是什么内容，只在头尾包一层，因此可以和标题、时间戳任意换序。
 */
public class BorderDecorator extends ReportDecorator {

    private final char border;

    public BorderDecorator(Report inner) {
        this(inner, '-');
    }

    public BorderDecorator(Report inner, char border) {
        super(inner);
        this.border = border;
    }

    @Override
    public List<String> lines() {
        List<String> body = inner.lines();
        int width = 16;
        for (String line : body) {
            width = Math.max(width, line.length());
        }
        String rule = repeat(border, width + 4);
        List<String> result = new ArrayList<>();
        result.add(rule);
        result.addAll(body);
        result.add(rule);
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
