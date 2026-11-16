package avicit.form.datagovernance.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 统一 REST API 响应封装
 *
 * <p>替代手动 {@code Map<String, Object>} 构造响应，提供类型安全与一致性。
 * 兼容前端现有字段名：success / message / data / total / pageNum / pageSize。</p>
 *
 * <h3>使用示例</h3>
 * <pre>{@code
 * // 简单成功（无数据）
 * return ApiResponse.success("删除成功");
 *
 * // 带数据成功
 * return ApiResponse.success(domainList);
 *
 * // 分页成功
 * return ApiResponse.page(records, totalCount, pageNum, pageSize);
 *
 * // 业务失败
 * return ApiResponse.fail("该名称已存在");
 * }</pre>
 *
 * @param <T> data 字段类型
 * @author datagovernance Team
 * @since 2026-07-21
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    // ==================== 核心字段 ====================

    /** 是否成功 */
    private boolean success;

    /** 提示消息 */
    private String message;

    /** 业务数据 */
    private T data;

    // ==================== 分页扩展字段（仅分页接口赋值） ====================

    /** 总记录数 */
    private Integer total;

    /** 当前页码 */
    private Integer pageNum;

    /** 每页条数 */
    private Integer pageSize;

    // ==================== 构造器 ====================

    public ApiResponse() {}

    // ==================== 静态工厂方法 ====================

    /**
     * 成功（无返回数据，默认消息 "OK"）
     */
    public static <T> ApiResponse<T> success() {
        return success(null, "OK");
    }

    /**
     * 成功（无返回数据，自定义消息）
     */
    public static <T> ApiResponse<T> success(String message) {
        return success(null, message);
    }

    /**
     * 成功（带返回数据，默认消息 "OK"）
     */
    public static <T> ApiResponse<T> success(T data) {
        return success(data, "OK");
    }

    /**
     * 成功（带返回数据 + 自定义消息）
     */
    public static <T> ApiResponse<T> success(T data, String message) {
        ApiResponse<T> r = new ApiResponse<>();
        r.success = true;
        r.data = data;
        r.message = message;
        return r;
    }

    /**
     * 失败（自定义错误消息）
     */
    public static <T> ApiResponse<T> fail(String message) {
        ApiResponse<T> r = new ApiResponse<>();
        r.success = false;
        r.message = message;
        return r;
    }

    /**
     * 错误（同 fail，用于异常处理场景，语义更明确）
     */
    public static <T> ApiResponse<T> error(String message) {
        ApiResponse<T> r = new ApiResponse<>();
        r.success = false;
        r.message = message;
        return r;
    }

    /**
     * 分页成功（data 为空列表时自动设为 {@code Collections.emptyList()}）
     *
     * @param data     当前页数据列表
     * @param total    总记录数
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     */
    public static <T> ApiResponse<List<T>> page(List<T> data, int total, int pageNum, int pageSize) {
        ApiResponse<List<T>> r = new ApiResponse<>();
        r.success = true;
        r.data = data != null ? data : Collections.emptyList();
        r.total = total;
        r.pageNum = pageNum;
        r.pageSize = pageSize;
        r.message = "OK";
        return r;
    }

    /**
     * 根据条件构造响应（常用于布尔值到成功/失败的映射）
     */
    public static <T> ApiResponse<T> of(boolean success, T data, String message) {
        ApiResponse<T> r = new ApiResponse<>();
        r.success = success;
        r.data = data;
        r.message = message;
        return r;
    }

    // ==================== Getter（Jackson 序列化需要） ====================

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public Integer getTotal() {
        return total;
    }

    public Integer getPageNum() {
        return pageNum;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    // ==================== Setter（框架反序列化兼容） ====================

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setData(T data) {
        this.data = data;
    }

    public void setTotal(Integer total) {
        this.total = total;
    }

    public void setPageNum(Integer pageNum) {
        this.pageNum = pageNum;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }
}
