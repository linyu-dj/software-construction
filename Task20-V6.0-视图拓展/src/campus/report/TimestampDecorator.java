package campus.report;

import campus.utils.TimeUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 时间戳装饰器（V5.1）：在报表末尾追加一行「生成时间」。
 * 时间格式统一走 TimeUtil，装饰器自己不定义格式。
 */
public class TimestampDecorator extends ReportDecorator {

    public TimestampDecorator(Report inner) {
        super(inner);
    }

    @Override
    public List<String> lines() {
        List<String> result = new ArrayList<>(inner.lines());
        result.add("生成时间：" + TimeUtil.format(LocalDateTime.now()));
        return result;
    }
}
