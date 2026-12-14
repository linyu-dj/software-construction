package campus.storage;

import java.util.List;

/**
 * 快照存储抽象（V5.2）。
 * <p>
 * 只定义「按名字存一组行、按名字读一组行」两件事，不关心底层是文本文件、
 * 属性文件还是进程内存。备份与恢复通过这个接口切换实现，DAO 一行不改。
 */
public interface Storage {

    /** 实现名称，用于界面展示与排查 */
    String name();

    /** 写入一份快照；同名快照会被整体覆盖 */
    void save(String snapshotName, List<String> lines);

    /** 读取一份快照；不存在时返回空列表 */
    List<String> load(String snapshotName);

    /** 快照是否存在 */
    boolean exists(String snapshotName);
}
