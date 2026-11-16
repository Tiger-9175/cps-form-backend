package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.StandardCheckService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 落标检查控制器
 *
 * <p>提供落标检查入口：单项检查、批量检查、按条目检查、生成检查SQL（预览用）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@RestController
@RequestMapping("/api/form")
public class StandardCheckController {

    private static final Logger log = LoggerFactory.getLogger(StandardCheckController.class);

    @Autowired
    private StandardCheckService checkService;

    /**
     * 对一条绑定记录执行落标检查
     *
     * <p>POST /api/form/standard-check/binding/{id}</p>
     * <p>返回: { isCompliant: 1|0, result: "..." }</p>
     */
    @PostMapping("/standard-check/binding/{id}")
    public ApiResponse<Map<String, Object>> checkBinding(@PathVariable Long id) {
        log.info("POST /api/form/standard-check/binding/{}", id);
        Map<String, Object> result = checkService.checkBinding(id);
        return ApiResponse.success(result);
    }

    /**
     * 全量落标检查
     *
     * <p>POST /api/form/standard-check/all</p>
     * <p>返回: { total, compliant, nonCompliant }</p>
     */
    @PostMapping("/standard-check/all")
    public ApiResponse<Map<String, Object>> checkAll() {
        log.info("POST /api/form/standard-check/all");
        Map<String, Object> result = checkService.checkAllBindings();
        return ApiResponse.success(result);
    }

    /**
     * 按标准条目ID批量检查
     *
     * <p>POST /api/form/standard-check/item/{itemId}</p>
     */
    @PostMapping("/standard-check/item/{itemId}")
    public ApiResponse<Map<String, Object>> checkByItemId(@PathVariable Long itemId) {
        log.info("POST /api/form/standard-check/item/{}", itemId);
        Map<String, Object> result = checkService.checkByItemId(itemId);
        return ApiResponse.success(result);
    }
}
