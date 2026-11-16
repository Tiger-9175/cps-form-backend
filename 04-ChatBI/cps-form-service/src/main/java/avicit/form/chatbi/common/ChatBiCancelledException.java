package avicit.form.chatbi.common;

/** 用户主动停止生成。 */
public class ChatBiCancelledException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ChatBiCancelledException(String message) {
        super(message);
    }
}
