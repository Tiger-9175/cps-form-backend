package avicit.form.resultshare.rest;

import avicit.form.resultshare.common.ApiResponse;
import avicit.form.resultshare.common.ResultShareException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * 全局业务异常处理（对应 dg 的 {@code DataGovernanceExceptionHandler}）。
 *
 * <p>信封无 {@code code} 字段（§12.4）：业务失败通过 {@code success=false + message} 表达。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@RestControllerAdvice
public class ResultShareExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ResultShareExceptionHandler.class);

    /**
     * 业务异常 → 200 + {success:false,message}。
     *
     * @param e 业务异常
     * @return 失败信封
     */
    @ExceptionHandler(ResultShareException.class)
    public ApiResponse<?> handleBusiness(ResultShareException e) {
        log.warn("业务异常: {}", e.getMessage());
        return ApiResponse.error(e.getMessage());
    }

    /**
     * 上传超限 → 标准文案（§12.4）。
     *
     * @param e 超限异常
     * @return 失败信封
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<?> handleUploadSize(MaxUploadSizeExceededException e) {
        log.warn("上传文件超限: {}", e.getMessage());
        return ApiResponse.error("文件大小超过 50MB 限制");
    }

    /**
     * 兜底异常 → 200 + {success:false,message}（与基线一致，不抛 500 HTML）。
     *
     * @param e 其它异常
     * @return 失败信封
     */
    @ExceptionHandler(Exception.class)
    public ApiResponse<?> handleOther(Exception e) {
        log.error("系统异常", e);
        return ApiResponse.error("系统异常: " + e.getMessage());
    }
}
