package avicit.form.dataproduct.common.exception;

import avicit.form.dataproduct.common.api.DpApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 数据标注平台 V2 异常出口。
 *
 * <p>只拦截 avicit.form.dataproduct 下的 Controller，不影响旧标注模块。</p>
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "avicit.form.dataproduct")
public class DpExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(DpExceptionHandler.class);

    @ExceptionHandler(DpBizException.class)
    public DpApiResponse<Object> handleBiz(DpBizException e) {
        return DpApiResponse.error(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public DpApiResponse<Object> handleOther(Exception e) {
        log.error("数据标注平台 V2 未处理异常", e);
        return DpApiResponse.error("DP-500-001", "服务异常，请稍后重试");
    }
}
