package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.entity.AssetLifecycleEvent;
import avicit.form.datagovernance.service.AssetLifecycleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 资产生命周期 Controller
 *
 * <p>提供生命周期事件的分页查询、单资产时间线与事件记录。</p>
 *
 * <p><b>路径前缀</b>：/api/form/asset-lifecycle</p>
 *
 * @author datagovernance Team
 * @since 2026-11-07
 */
@RestController
@RequestMapping("/api/form")
public class AssetLifecycleController {

    @Autowired
    private AssetLifecycleService assetLifecycleService;

    /**
     * 生命周期事件分页查询
     * GET /api/form/asset-lifecycle/page
     *
     * @param businessObjectId 业务对象ID（可选）
     * @param eventType        事件类型（可选）
     * @param dataLayer        数据分层 HOT/WARM/COLD（可选）
     * @param pageNum          当前页码
     * @param pageSize         每页条数
     * @return 分页列表
     */
    @GetMapping("/asset-lifecycle/page")
    public ApiResponse<?> page(@RequestParam(required = false) Long businessObjectId,
                               @RequestParam(required = false) String eventType,
                               @RequestParam(required = false) String dataLayer,
                               @RequestParam(defaultValue = "1") Integer pageNum,
                               @RequestParam(defaultValue = "20") Integer pageSize) {
        try {
            PageResult<AssetLifecycleEvent> pr =
                    assetLifecycleService.page(businessObjectId, eventType, dataLayer, pageNum, pageSize);
            return ApiResponse.page(pr.getItems(), (int) pr.getTotal(), pr.getPageNum(), pr.getPageSize());
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 单资产生命周期时间线
     * GET /api/form/asset-lifecycle/{businessObjectId}
     *
     * @param businessObjectId 业务对象ID
     * @return 事件列表（按时间正序）
     */
    @GetMapping("/asset-lifecycle/{businessObjectId}")
    public ApiResponse<?> timeline(@PathVariable Long businessObjectId) {
        try {
            return ApiResponse.success(assetLifecycleService.timeline(businessObjectId));
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 记录生命周期事件（冻结/退役/恢复/变更等操作留痕）
     * POST /api/form/asset-lifecycle
     *
     * @param body 事件参数，businessObjectId 与 eventType 必填
     * @return 操作结果
     */
    @PostMapping("/asset-lifecycle")
    public ApiResponse<?> record(@RequestBody Map<String, Object> body) {
        try {
            assetLifecycleService.record(body);
            return ApiResponse.success("事件已记录");
        } catch (IllegalArgumentException e) {
            return ApiResponse.fail(e.getMessage());
        } catch (Exception e) {
            return ApiResponse.fail("记录生命周期事件失败：" + e.getMessage());
        }
    }
}
