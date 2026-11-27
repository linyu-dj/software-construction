package campus.store;

import campus.entity.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 内存用户存储
 * 视图层不需要自己遍历，更不需要知道数据从文件来还是从内存来。
 * 职责边界：只做集合管理与查询。
 */
public class UserStore {

    private final List<User> users = new ArrayList<>();

    /** 启动时用文件加载结果填充，会先清空当前内容，保证内存与文件一致 */
    public void replaceAll(List<User> loaded) {
        users.clear();
        if (loaded != null) {
            users.addAll(loaded);
        }
    }

    public boolean isEmpty() {
        return users.isEmpty();
    }

    public int size() {
        return users.size();
    }

    /** 新增用户：调用前必须已完成校验 */
    public void add(User user) {
        users.add(user);
    }

    /** 按用户名查找，找不到返回 null（null 由调用方决定转成哪种异常） */
    public User findByUsername(String username) {
        for (User user : users) {
            if (user.getUsername().equals(username)) {
                return user;
            }
        }
        return null;
    }

    public boolean exists(String username) {
        return findByUsername(username) != null;
    }

    /**返回只读快照，供持久化使用。*/
    public List<User> snapshot() {
        return Collections.unmodifiableList(new ArrayList<>(users));
    }
}
