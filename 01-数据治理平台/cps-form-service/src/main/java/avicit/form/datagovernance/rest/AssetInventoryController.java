package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.AssetInventoryStatsVO;
import avicit.form.datagovernance.entity.AssetInventorySnapshot;
import avicit.form.datagovernance.service.IAssetInventoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 资产盘点 Controller
 *
 * <p>提供资产盘点的触发执行、统计概览与盘点快照分页查询接口。</p>
 *
 * <p><b>路径前缀</b>：/api/form/asset-inventory</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
@RestController
@RequestMapping("/api/form")
public class AssetInventoryController {

    @Autowired
    private IAssetInventoryService assetInventoryService;

    /**
     * 触发资产盘点（手动生成快照）
     * POST /api/form/asset-inventory/run
     *
     * @return 本次盘点生成的快照
     */
    @PostMapping("/asset-inventory/run")
    public ApiResponse<?> runInventory() {
        try {
            AssetInventorySnapshot data = assetInventoryService.runInventory();
            return ApiResponse.success(data, "盘点完成");
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 获取资产盘点统计概览（实时计算）
     * GET /api/form/asset-inventory/stats
     *
     * @return 盘点统计 VO
     */
    @GetMapping("/asset-inventory/stats")
    public ApiResponse<?> getStats() {
        try {
            AssetInventoryStatsVO data = assetInventoryService.getStats();
            return ApiResponse.success(data);
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 分页查询盘点快照列表
     * GET /api/form/asset-inventory/snapshot/list
     *
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 分页列表
     */
    @GetMapping("/asset-inventory/snapshot/list")
    public ApiResponse<?> getSnapshotList(@RequestParam(defaultValue = "1") Integer pageNum,
                                          @RequestParam(defaultValue = "20") Integer pageSize) {
        try {
            PageResult<AssetInventorySnapshot> pr = assetInventoryService.getSnapshotList(pageNum, pageSize);
            return ApiResponse.page(pr.getItems(), (int) pr.getTotal(), pr.getPageNum(), pr.getPageSize());
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }
}
