package campus.report;

import java.util.List;

/**
 * 报表装饰器基类（V5.1）。
 * <p>
 * 持有一个同类对象，默认把所有调用原样转发；子类只在需要的方法上包一层，
 * 其余方法不重写。这是装饰器能做到「任意叠加」的关键：每层只关心自己的那一行。
 */
public abstract class ReportDecorator implements Report {

    protected final Report inner;

    protected ReportDecorator(Report inner) {
        if (inner == null) {
            throw new IllegalArgumentException("被装饰的报表不能为 null。");
        }
        this.inner = inner;
    }

    @Override
    public String title() {
        return inner.title();
    }

    @Override
    public List<String> lines() {
        return inner.lines();
    }
}
