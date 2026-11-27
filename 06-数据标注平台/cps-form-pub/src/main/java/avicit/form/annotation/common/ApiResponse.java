package avicit.form.annotation.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.Serializable;

/**
 * 统一响应信封 —— 与 CPS-FORM 宿主（data-governance / result-share）逐字段一致。
 *
 * <p>前端判定约定：{@code success === false} 即失败并弹出 {@code message}；
 * 分页数据固定放在 {@code data.items}，同时把 total/pageNum/pageSize 平铺到外层。</p>
 *
 * @param <T> 业务数据类型
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private boolean success;
    private String message;
    private T data;
    private Integer total;
    private Integer pageNum;
    private Integer pageSize;

    public ApiResponse() {
    }

    public static <T> ApiResponse<T> success() {
        return success(null, "OK");
    }

    public static <T> ApiResponse<T> success(T data) {
        return success(data, "OK");
    }

    public static <T> ApiResponse<T> success(String message) {
        return success(null, message);
    }

    public static <T> ApiResponse<T> success(T data, String message) {
        ApiResponse<T> r = new ApiResponse<T>();
        r.success = true;
        r.data = data;
        r.message = message;
        return r;
    }

    public static <T> ApiResponse<T> fail(String message) {
        ApiResponse<T> r = new ApiResponse<T>();
        r.success = false;
        r.message = message;
        return r;
    }

    public static <T> ApiResponse<PageResult<T>> page(PageResult<T> page) {
        if (page == null) {
            return fail("查询失败");
        }
        ApiResponse<PageResult<T>> r = new ApiResponse<PageResult<T>>();
        r.success = true;
        r.message = "OK";
        r.data = page;
        r.total = (int) page.getTotal();
        r.pageNum = page.getPageNum();
        r.pageSize = page.getPageSize();
        return r;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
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

    public Integer getTotal() {
        return total;
    }

    public void setTotal(Integer total) {
        this.total = total;
    }

    public Integer getPageNum() {
        return pageNum;
    }

    public void setPageNum(Integer pageNum) {
        this.pageNum = pageNum;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }
}
