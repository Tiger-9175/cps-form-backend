package avicit.form.dataproduct.common.exception;

/**
 * 数据标注平台 V2 业务异常。
 */
public class DpBizException extends RuntimeException {

    private final String code;

    public DpBizException(String message) {
        this("DP-400-001", message);
    }

    public DpBizException(String code, String message) {
        super(message);
        this.code = code;
    }

    public DpBizException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
