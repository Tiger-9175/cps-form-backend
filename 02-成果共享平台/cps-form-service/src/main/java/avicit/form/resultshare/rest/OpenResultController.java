package avicit.form.resultshare.rest;

import avicit.form.resultshare.common.OpenApiException;
import avicit.form.resultshare.config.OpenApiAuthFilter;
import avicit.form.resultshare.dto.OpenApiResponse;
import avicit.form.resultshare.dto.OpenResultList;
import avicit.form.resultshare.service.OpenResultQueryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

/**
 * 开放接口 —— 成果清单（供其他应用系统调用）。
 *
 * <pre>
 * GET /api/open/v1/results                       # 全部类型
 * GET /api/open/v1/results?categoryCode=XXX      # 指定类型（父节点含子树）
 * Authorization: App &lt;appKey&gt;:&lt;appSecret&gt;
 * </pre>
 *
 * <p>鉴权由 {@link OpenApiAuthFilter} 完成，本类只做业务与错误码映射。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
@RestController
@RequestMapping("/api/open/v1")
public class OpenResultController {

    private static final Logger log = LoggerFactory.getLogger(OpenResultController.class);

    @Autowired
    private OpenResultQueryService queryService;

    /**
     * 按需获取成果清单（全量，不分页）。
     *
     * @param categoryCode 成果类型编码，可选；不传返回全部类型
     * @param request      用于取鉴权阶段写入的 appKey / requestId
     * @return 统一信封
     */
    @GetMapping("/results")
    public ResponseEntity<OpenApiResponse<OpenResultList>> results(
            @RequestParam(value = "categoryCode", required = false) String categoryCode,
            HttpServletRequest request) {

        String appKey = (String) request.getAttribute(OpenApiAuthFilter.ATTR_APP_KEY);
        String requestId = (String) request.getAttribute(OpenApiAuthFilter.ATTR_REQUEST_ID);

        try {
            OpenResultList data = queryService.query(appKey, categoryCode);
            return ResponseEntity.ok(OpenApiResponse.ok(data, requestId));
        } catch (OpenApiException e) {
            return ResponseEntity.status(e.getHttpStatus())
                    .body(OpenApiResponse.error(e.getCode(), e.getMessage(), requestId));
        } catch (Exception e) {
            // 不把 SQL / 堆栈暴露给外部，只回 requestId 供运维定位
            log.error("开放接口查询失败 requestId={} appKey={} categoryCode={}",
                    requestId, appKey, categoryCode, e);
            return ResponseEntity.status(500)
                    .body(OpenApiResponse.error("50001",
                            "服务内部错误，请联系管理员并提供 requestId: " + requestId, requestId));
        }
    }
}
