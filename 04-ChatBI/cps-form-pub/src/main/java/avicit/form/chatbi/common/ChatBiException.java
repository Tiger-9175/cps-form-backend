package avicit.form.chatbi.common;

/** 智能问数业务异常：由 ChatBiExceptionHandler 统一转 success=false。 */
public class ChatBiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ChatBiException(String message) {
        super(message);
    }

    public ChatBiException(String message, Throwable cause) {
        super(message, cause);
    }
}
