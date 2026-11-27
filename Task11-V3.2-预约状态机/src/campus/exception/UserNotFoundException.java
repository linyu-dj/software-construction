package campus.exception;

/** 登录时账号不存在 */
public class UserNotFoundException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public UserNotFoundException(String message) {
        super(message);
    }
}
