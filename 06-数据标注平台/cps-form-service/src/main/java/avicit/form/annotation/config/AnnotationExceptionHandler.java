package avicit.form.annotation.config;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.BizException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * 统一异常出口：业务异常只回消息，系统异常记日志后回兜底文案。
 */
@RestControllerAdvice(basePackages = "avicit.form.annotation.rest")
public class AnnotationExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(AnnotationExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ApiResponse<?> handleBiz(BizException e) {
        return ApiResponse.fail(e.getMessage());
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ApiResponse<?> handleDuplicate(DuplicateKeyException e) {
        log.warn("唯一约束冲突: {}", e.getMessage());
        return ApiResponse.fail("数据已存在（编码或名称重复），请更换后重试");
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, HttpMessageNotReadableException.class})
    public ApiResponse<?> handleBadRequest(Exception e) {
        log.warn("请求参数不合法: {}", e.getMessage());
        return ApiResponse.fail("请求参数不合法：" + e.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ApiResponse<?> handleUploadSize(MaxUploadSizeExceededException e) {
        return ApiResponse.fail("上传文件超过大小限制");
    }

    @ExceptionHandler(Exception.class)
    public ApiResponse<?> handleOther(Exception e) {
        log.error("接口处理异常", e);
        String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        return ApiResponse.fail("服务异常：" + msg);
    }
}
