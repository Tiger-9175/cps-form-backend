package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.ColumnImpactPredictRequest;
import avicit.form.datagovernance.dto.ColumnLineageBuildRequest;
import avicit.form.datagovernance.dto.PredictImpactReviewRequest;
import avicit.form.datagovernance.service.ColumnLineageService;
import avicit.form.datagovernance.service.ISchemaBrowserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 字段血缘分析 Controller
 *
 * <p>提供字段级血缘构建、上下游查询、变更影响预测、预测审核等功能。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestController
@RequestMapping("/api/form")
public class ColumnLineageController {

    @Autowired
    private ColumnLineageService columnLineageService;

    @Autowired
    private ISchemaBrowserService schemaBrowserService;

    /**
     * 构建字段血缘（三层策略：FK约束解析 → 命名推断 → 表关系展开）
     * 前端调用 POST /column-lineage/build
     * owners：按用户需求选择单个/多个 schema（表空间）扫描。
     * 为空时扫描平台全部治理 schema（LCQD / CPS% / DATAGOV）。
     * owner：兼容旧契约的单一取值，优先使用 owners。
     */
    @PostMapping("/column-lineage/build")
    public ApiResponse<?> buildColumnLineage(@RequestBody @Valid ColumnLineageBuildRequest request) {
        List<String> owners = resolveOwners(request);
        // 先清理 COLUMN_LINEAGE 旧数据，再逐 owner 执行三层策略重建（单事务原子性由 Service 保证）
        Map<String, Object> result = columnLineageService.rebuildAll(owners);
        return ApiResponse.success(result);
    }

    /**
     * 解析实际扫描的 schema 集合。
     * 优先取 request.owners 非空值；否则取 request.owner；两者皆空则回退到全部治理 schema。
     */
    private List<String> resolveOwners(ColumnLineageBuildRequest request) {
        List<String> result = new ArrayList<>();
        if (request.getOwners() != null) {
            for (String o : request.getOwners()) {
                if (o != null && !o.trim().isEmpty()) result.add(o.trim().toUpperCase());
            }
        }
        if (result.isEmpty() && request.getOwner() != null && !request.getOwner().trim().isEmpty()) {
            result.add(request.getOwner().trim().toUpperCase());
        }
        if (result.isEmpty()) {
            result.addAll(schemaBrowserService.getGovernedOwners());
        }
        return result;
    }

    /**
     * 字段下游血缘
     * 直接返回下游链路数组（parent→child 方向 BFS），避免 getColumnLineage 的
     * {upstream, downstream} 聚合结构与 success/data/message 响应契约错位导致前端恒报"请求失败"
     */
    @GetMapping("/column-lineage/downstream")
    public ApiResponse<?> getDownstream(
            @RequestParam String tableName,
            @RequestParam String columnName,
            @RequestParam(defaultValue = "3") int maxDepth) {
        List<Map<String, Object>> downstream = columnLineageService.getFieldDownstream(tableName, columnName, maxDepth);
        return ApiResponse.success(downstream);
    }

    /**
     * 字段上游血缘
     * 直接返回上游链路数组（child→parent 方向 BFS），契约同 downstream
     */
    @GetMapping("/column-lineage/upstream")
    public ApiResponse<?> getUpstream(
            @RequestParam String tableName,
            @RequestParam String columnName,
            @RequestParam(defaultValue = "3") int maxDepth) {
        List<Map<String, Object>> upstream = columnLineageService.getFieldUpstream(tableName, columnName, maxDepth);
        return ApiResponse.success(upstream);
    }

    /**
     * 预测变更影响
     * 前端传入 tableName/columnName/changeType，返回受影响字段列表及风险等级
     */
    @PostMapping("/column-lineage/predict-impact")
    public ApiResponse<?> predictImpact(@RequestBody @Valid ColumnImpactPredictRequest request) {
        String tableName = request.getTableName();
        String columnName = request.getColumnName();
        String changeType = request.getChangeType() != null ? request.getChangeType() : "MODIFY_TYPE";
        Map<String, Object> result = columnLineageService.predictColumnChangeImpact(tableName, columnName, changeType);
        return ApiResponse.success(result);
    }

    /**
     * 影响预测分页列表
     * 支持按 status 筛选（PENDING/NOTIFIED/APPROVED/REJECTED）
     */
    @GetMapping("/column-lineage/predict-impact/page")
    public ApiResponse<?> getPredictImpactPage(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String status) {
        Map<String, Object> result = columnLineageService.getPredictImpactPage(pageNum, pageSize, status);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> list = (List<Map<String, Object>>) result.get("list");
        int total = (int) result.get("total");
        return ApiResponse.page(list, total, pageNum, pageSize);
    }

    /**
     * 审核影响预测
     * 前端传入 action: approve(批准) / reject(拒绝)
     * id 参数支持两种格式：
     *   - 纯数字聚合 ID：整行聚合级审核（向后兼容旧数据/旧前端）
     *   - "{聚合ID}_idx{明细idx}"：单条受影响明细粒度审核——点击某一行"批准"只影响这一行
     *   （分隔符用 _idx 而非 #，避免浏览器将 # 后内容当 URL fragment 截断导致 404）
     */
    @PutMapping("/column-lineage/predict-impact/{id}/review")
    public ApiResponse<?> reviewPredictImpact(@PathVariable String id,
                                              @RequestBody @Valid PredictImpactReviewRequest request) {
        String action = request.getAction();
        String status;
        if ("approve".equalsIgnoreCase(action)) {
            status = "APPROVED";
        } else if ("reject".equalsIgnoreCase(action)) {
            status = "REJECTED";
        } else {
            return ApiResponse.error("无效的审核动作: " + action);
        }
        columnLineageService.reviewPrediction(id, status);
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        data.put("status", status);
        return ApiResponse.success(data);
    }
}
