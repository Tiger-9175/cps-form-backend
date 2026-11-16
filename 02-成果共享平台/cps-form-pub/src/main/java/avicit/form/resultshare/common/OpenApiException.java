package avicit.form.resultshare.common;

/**
 * 开放接口业务异常（携带对外错误码与 HTTP 状态码）。
 *
 * <p>与内部 {@link ResultShareException} 分开：内部异常由全局处理器转成
 * {@code {success:false}}，对外契约需要字符串错误码，不能混用。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
public class OpenApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 对外错误码 */
    private final String code;

    /** 建议的 HTTP 状态码 */
    private final int httpStatus;

    public OpenApiException(String code, int httpStatus, String message) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }

    public String getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
