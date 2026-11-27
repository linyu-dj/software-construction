package campus.exception;

/** 注册时账号已被占用 */
public class UserExistsException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public UserExistsException(String message) {
        super(message);
    }
}
