package avicit.form.dataproduct.common.api;

/**
 * 数据标注平台 V2 统一响应信封。
 *
 * @param <T> 数据类型
 */
public class DpApiResponse<T> {

    private boolean success;
    private String code;
    private String message;
    private T data;

    public static <T> DpApiResponse<T> success(T data) {
        return success(data, "OK");
    }

    public static <T> DpApiResponse<T> success(T data, String message) {
        DpApiResponse<T> response = new DpApiResponse<T>();
        response.setSuccess(true);
        response.setCode("0");
        response.setMessage(message);
        response.setData(data);
        return response;
    }

    public static <T> DpApiResponse<T> error(String code, String message) {
        DpApiResponse<T> response = new DpApiResponse<T>();
        response.setSuccess(false);
        response.setCode(code);
        response.setMessage(message);
        return response;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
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

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
