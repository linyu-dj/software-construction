package campus.exception;

/**
 * 资源被占用异常：资源当前不是「可预约」时，新的预约申请不能提交。
 * <p>
 * V3.2 起资源状态与预约状态联动：通过审核会把资源置为 OCCUPIED，
 * 此时再有学生提交预约，必须明确指出是「资源被占用」而不是别的原因。
 */
public class ResourceOccupiedException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public ResourceOccupiedException(String message) {
        super(message);
    }
}
