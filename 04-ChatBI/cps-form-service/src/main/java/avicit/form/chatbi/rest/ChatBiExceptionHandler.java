package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 智能问数异常兜底：业务异常恒 HTTP 200 + success=false（与 resultshare 口径一致），
 * 避免前端把 4xx/5xx 当成网络故障。
 */
@RestControllerAdvice(basePackages = "avicit.form.chatbi.rest")
public class ChatBiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ChatBiExceptionHandler.class);

    @ExceptionHandler(ChatBiException.class)
    public ApiResponse<Void> handleBusiness(ChatBiException e) {
        return ApiResponse.fail(e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ApiResponse<Void> handleIllegalArgument(IllegalArgumentException e) {
        return ApiResponse.fail(e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleOther(Exception e) {
        log.error("ChatBI request failed", e);
        String msg = e.getMessage();
        return ApiResponse.fail(msg == null || msg.trim().isEmpty() ? "服务异常，请稍后重试" : msg);
    }
}
