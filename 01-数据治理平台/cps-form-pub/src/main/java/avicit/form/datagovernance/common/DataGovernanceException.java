package avicit.form.datagovernance.common;

/**
 * 数据治理业务异常。
 *
 * <p>用于替代 Controller 内散落的 try/catch + result.put("success", false) 样板代码，
 * 由 {@link avicit.form.datagovernance.rest.DataGovernanceExceptionHandler} 统一处理，
 * 返回标准化的 {@code {success:false, message}} 结构，避免异常信息散落、且保留具体错误信息。</p>
 *
 * <p>使用约定：业务逻辑校验不通过时直接 {@code throw new DataGovernanceException("具体消息")}，
 * 不再手动拼装 result Map。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-10
 */
public class DataGovernanceException extends RuntimeException {

    private final String code;

    public DataGovernanceException(String message) {
        super(message);
        this.code = "BUSINESS_ERROR";
    }

    public DataGovernanceException(String message, Throwable cause) {
        super(message, cause);
        this.code = "BUSINESS_ERROR";
    }

    public DataGovernanceException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
