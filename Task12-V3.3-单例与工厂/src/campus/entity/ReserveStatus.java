package campus.entity;

/**
 * 预约状态枚举（V3.2）。
 * <p>
 * 四个状态构成一条单向流转线，只有四条边合法：
 * PENDING → PASS、PENDING → REJECT、PENDING → CANCEL、PASS → CANCEL。
 * 其余组合（例如 PASS → REJECT、REJECT → CANCEL）都是非法变更，业务层一律拦截。
 * <p>
 * 把「哪些流转合法」写在枚举里，而不是散落在各个 if 里：
 * 规则只有一份，改状态机不用去翻业务代码。
 */
public enum ReserveStatus {

    PENDING("待审核"),
    PASS("已通过"),
    REJECT("已驳回"),
    CANCEL("已取消");

    /** 界面展示用中文标签 */
    private final String label;

    ReserveStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * 从落盘值还原状态，不认识返回 null。
     * 解析失败由读取方决定跳过整行，枚举本身不猜默认值。
     */
    public static ReserveStatus parse(String text) {
        if (text == null) {
            return null;
        }
        for (ReserveStatus status : values()) {
            if (status.name().equals(text.trim())) {
                return status;
            }
        }
        return null;
    }

    /**
     * 状态机核心：当前状态能否流转到目标状态。
     * <p>
     * 四条合法边之外全部返回 false，业务层据此抛 InvalidReserveStateException。
     */
    public boolean canTransferTo(ReserveStatus target) {
        if (target == null) {
            return false;
        }
        if (this == PENDING) {
            return target == PASS || target == REJECT || target == CANCEL;
        }
        if (this == PASS) {
            return target == CANCEL;
        }
        // REJECT 与 CANCEL 是终态，不允许再变
        return false;
    }

    /** 该状态是否已经走到终点，不能再变更 */
    public boolean isFinal() {
        return this == REJECT || this == CANCEL;
    }

    @Override
    public String toString() {
        return label;
    }
}
