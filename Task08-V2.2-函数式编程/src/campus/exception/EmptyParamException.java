package campus.exception;

/** 必填参数为空 */
public class EmptyParamException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public EmptyParamException(String message) {
        super(message);
    }
}
