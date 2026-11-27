package avicit.form.annotation.common;

/**
 * 业务异常：消息直接透出到前端 message，不打印堆栈。
 */
public class BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BizException(String message) {
        super(message);
    }

    public BizException(String message, Throwable cause) {
        super(message, cause);
    }
}
