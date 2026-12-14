package campus.storage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 进程内存存储（V5.2）。
 * <p>
 * 快照只存在内存里，进程结束就消失。用途是演示「存储可以完全脱离文件」，
 * 以及在测试里做无 IO 的快照验证。Map 用 ConcurrentHashMap，多线程写入安全。
 */
public class MemoryStorage implements Storage {

    private static final Map<String, List<String>> SNAPSHOTS = new ConcurrentHashMap<>();

    @Override
    public String name() {
        return "进程内存（ConcurrentHashMap）";
    }

    @Override
    public void save(String snapshotName, List<String> lines) {
        SNAPSHOTS.put(snapshotName, Collections.unmodifiableList(new ArrayList<>(lines)));
    }

    @Override
    public List<String> load(String snapshotName) {
        List<String> lines = SNAPSHOTS.get(snapshotName);
        return lines == null ? new ArrayList<>() : new ArrayList<>(lines);
    }

    @Override
    public boolean exists(String snapshotName) {
        return SNAPSHOTS.containsKey(snapshotName);
    }

    /** 仅供测试与演示：清空全部内存快照 */
    public void clear() {
        SNAPSHOTS.clear();
    }
}
