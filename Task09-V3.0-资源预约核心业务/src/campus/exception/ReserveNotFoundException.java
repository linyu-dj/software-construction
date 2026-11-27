package campus.exception;

/** 预约记录不存在：按记录编号查找失败时抛出 */
public class ReserveNotFoundException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public ReserveNotFoundException(String message) {
        super(message);
    }
}
