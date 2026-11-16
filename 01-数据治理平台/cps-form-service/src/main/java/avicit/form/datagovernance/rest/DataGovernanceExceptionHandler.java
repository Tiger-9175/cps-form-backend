package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.DataGovernanceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * 全局 REST 异常处理器
 *
 * <p>统一拦截 Controller 层抛出的异常，返回标准的 {@link ApiResponse} 响应。
 * 配合 Controller 层移除 try/catch 使用，异常交由此处集中处理。</p>
 *
 * <p>响应格式兼容前端 {@code response.success / response.message}</p>
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestControllerAdvice
public class DataGovernanceExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(DataGovernanceExceptionHandler.class);

    // ==================== 错误级别常量 ====================

    public static final String ERR_FORBIDDEN  = "FORBIDDEN";
    public static final String ERR_CONFLICT    = "CONFLICT";
    public static final String ERR_SERVER      = "SERVER_ERROR";
    public static final String ERR_BAD_REQUEST = "BAD_REQUEST";

    // ==================== 异常处理 ====================

    /**
     * 业务异常 —— 返回 400
     */
    @ExceptionHandler(DataGovernanceException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<?> handleDataGovernanceException(DataGovernanceException e, HttpServletRequest request) {
        log.warn("[{}] 业务异常: {} - 路径={}", e.getCode(), e.getMessage(), request.getRequestURI(), e);
        return fail(e.getMessage(), e.getCode(), ERR_BAD_REQUEST);
    }

    /**
     * 404 未找到处理器 —— 返回 404 友好提示
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiResponse<?> handleNoHandlerFound(NoHandlerFoundException e, HttpServletRequest request) {
        log.warn("[NOT_FOUND] 接口不存在 - 路径={}", request.getRequestURI());
        return fail("接口不存在: " + request.getRequestURI(), "NOT_FOUND", "NOT_FOUND");
    }

    /**
     * 缺少必填请求参数 —— 返回 400（V3.1 新增，避免兜底成 500）
     */
    @ExceptionHandler(org.springframework.web.bind.MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<?> handleMissingParam(org.springframework.web.bind.MissingServletRequestParameterException e,
                                             HttpServletRequest request) {
        log.warn("[BAD_REQUEST] 缺少必填参数 - 路径={}, 参数={}", request.getRequestURI(), e.getParameterName());
        return fail("缺少必填参数: " + e.getParameterName(), "BAD_REQUEST", ERR_BAD_REQUEST);
    }

    /**
     * 请求体参数校验失败（@Valid）—— 返回 400（V3.1 新增）
     */
    @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<?> handleValidation(org.springframework.web.bind.MethodArgumentNotValidException e,
                                           HttpServletRequest request) {
        String msg = "参数校验失败";
        if (e.getBindingResult() != null && e.getBindingResult().getFieldError() != null) {
            msg = e.getBindingResult().getFieldError().getDefaultMessage();
        }
        log.warn("[BAD_REQUEST] 参数校验失败 - 路径={}, {}", request.getRequestURI(), msg);
        return fail(msg, "BAD_REQUEST", ERR_BAD_REQUEST);
    }

    /**
     * 请求体不可读（JSON 格式错误/缺失）—— 返回 400（V3.1 新增）
     */
    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<?> handleNotReadable(org.springframework.http.converter.HttpMessageNotReadableException e,
                                            HttpServletRequest request) {
        log.warn("[BAD_REQUEST] 请求体不可读 - 路径={}, {}", request.getRequestURI(), e.getMessage());
        return fail("请求体格式错误或缺失", "BAD_REQUEST", ERR_BAD_REQUEST);
    }

    /**
     * 通用异常 —— 返回 500
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResponse<?> handleException(Exception e, HttpServletRequest request) {
        log.error("[SERVER_ERROR] 系统内部错误 - 路径={}", request.getRequestURI(), e);
        return fail("系统内部错误，请联系管理员", "EXCEPTION", ERR_SERVER);
    }

    // ==================== 辅助方法 ====================

    /** 构造失败响应（含级别） */
    static ApiResponse<?> fail(String message, String code, String level) {
        ApiResponse<Map<String, Object>> r = new ApiResponse<>();
        r.setSuccess(false);
        r.setMessage(message);

        // 扩展信息：错误码 + 级别
        Map<String, Object> data = new HashMap<>();
        data.put("errorCode", code);
        data.put("errorLevel", level);
        r.setData(data);

        return r;
    }
}
