package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.LineageAddRequest;
import avicit.form.datagovernance.service.ILineageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/form/lineage")
public class LineageController {

    @Autowired
    private ILineageService lineageService;

    /**
     * 获取已通过审批的关系列表（增强版，含表空间信息）
     *
     * @return 已通过的关系列表
     */
    @GetMapping("/approved-relations-enhanced")
    public ApiResponse<List<Map<String, Object>>> getApprovedRelationsEnhanced() {
        return ApiResponse.success(lineageService.getApprovedRelationsEnhanced());
    }

    /**
     * 获取血缘图谱数据（图形可视化）
     */
    @GetMapping("/graph")
    public ApiResponse<Map<String, Object>> getLineageGraph(
            @RequestParam String tableName,
            @RequestParam(required = false) String tablespace,
            @RequestParam(defaultValue = "both") String direction) {
        return ApiResponse.success(lineageService.getLineageGraphAsMap(tableName, tablespace, direction));
    }

    /**
     * 获取表的上下游血缘路径列表
     *
     * <p>返回路径边列表（fromTable→toTable），含数仓分层 fromLayerType/toLayerType，
     * 供前端"逐级路径列表"展示与分层筛选。</p>
     *
     * @param tableName 起始表名
     * @param direction 方向（downstream=下游追踪，upstream=上游溯源），默认 downstream
     * @param maxDepth  最大递归深度，默认 3
     */
    @GetMapping("/list")
    public ApiResponse<List<Map<String, Object>>> getLineageList(
            @RequestParam String tableName,
            @RequestParam(defaultValue = "downstream") String direction,
            @RequestParam(defaultValue = "3") int maxDepth) {
        return ApiResponse.success(lineageService.getPaths(tableName, direction, maxDepth));
    }

    /**
     * 血缘影响范围统计（2026-08-31 修复：后端 getLineageStats 已实现但一直未暴露路由，
     * 前端影响范围统计因此永远为空）
     *
     * <p>GET /api/form/lineage/stats?tableName=&direction=&maxDepth=
     * 返回 tableName/affectedTableCount/maxDepth/crossSpaceCount/totalNodes/hasCycle。</p>
     */
    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> getLineageStats(
            @RequestParam String tableName,
            @RequestParam(defaultValue = "downstream") String direction,
            @RequestParam(defaultValue = "3") int maxDepth) {
        return ApiResponse.success(lineageService.getLineageStats(tableName, direction, maxDepth));
    }

    /**
     * 添加血缘关系
     */
    @PostMapping("/add")
    public ApiResponse<?> addLineage(@RequestBody @Valid LineageAddRequest request) {
        // 直接调用 Service 的 DTO 重载方法
        lineageService.addLineage(request);
        return ApiResponse.success(true);
    }

    /**
     * 删除血缘关系
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> deleteLineage(@PathVariable Long id) {
        lineageService.deleteLineage(id);
        return ApiResponse.success(true);
    }
}
