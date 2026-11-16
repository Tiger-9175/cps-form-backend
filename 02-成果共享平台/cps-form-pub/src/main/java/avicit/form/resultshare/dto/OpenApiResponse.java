package avicit.form.resultshare.dto;

import java.io.Serializable;

/**
 * 对外开放接口统一响应信封。
 *
 * <p>与平台内部的 {@code ApiResponse}（success/message/data）刻意区分：
 * 对外用字符串错误码 + requestId，便于第三方排障时提供给运维定位。</p>
 *
 * @param <T> 业务数据类型
 * @author resultshare Team
 * @since 2026-11-03
 */
public class OpenApiResponse<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 0 = 成功；非 0 见接口文档错误码表 */
    private String code;

    private String message;

    /** 请求追踪号（同时回写到响应头 X-Request-Id） */
    private String requestId;

    private T data;

    public static <T> OpenApiResponse<T> ok(T data, String requestId) {
        OpenApiResponse<T> r = new OpenApiResponse<T>();
        r.code = "0";
        r.message = "OK";
        r.requestId = requestId;
        r.data = data;
        return r;
    }

    public static <T> OpenApiResponse<T> error(String code, String message, String requestId) {
        OpenApiResponse<T> r = new OpenApiResponse<T>();
        r.code = code;
        r.message = message;
        r.requestId = requestId;
        return r;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
