package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.dao.ColumnLineageDao;
import avicit.form.datagovernance.common.DataGovernanceConstants;
import avicit.form.datagovernance.entity.ColumnLineage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 字段级血缘解析服务（Facade）
 * 作为 Controller 唯一入口，委托给 LineageBuilderService、ImpactAnalysisService 等子领域服务。
 * 自身保留 BFS 图遍历查询及基础 CRUD 方法。
 *
 * @author Data Governance Team
 */
@Service
@DS("lcqd")
public class ColumnLineageService {

    private static final Logger log = LoggerFactory.getLogger(ColumnLineageService.class);

    @Autowired
    private ColumnLineageDao columnLineageDao;

    @Autowired
    private LineageBuilderService lineageBuilder;

    @Autowired
    private ImpactAnalysisService impactAnalysisService;

    private static final int BFS_MAX_DEPTH = 5;
    private static final String SEPARATOR = ".";

    // ==================== 委托：LineageBuilderService ====================

    /**
     * 委托 LineageBuilderService：FK约束解析
     */
    public int parseFKConstraints(String owner) {
        return lineageBuilder.parseFKConstraints(owner);
    }

    /**
     * 委托 LineageBuilderService：命名推断
     */
    public int inferByNaming(String owner) {
        return lineageBuilder.inferByNaming(owner);
    }

    /**
     * 委托 LineageBuilderService：表关系展开
     */
    public int expandFromTableRelations() {
        return lineageBuilder.expandFromTableRelations();
    }

    /**
     * 委托 LineageBuilderService：全量构建字段血缘
     */
    public Map<String, Object> buildAll(String owner) {
        List<String> owners = new ArrayList<>();
        if (owner != null && !owner.trim().isEmpty()) {
            owners.add(owner.trim());
        }
        return lineageBuilder.buildAll(owners);
    }

    /**
     * 全量重建字段血缘（先清理后重建，单事务原子执行）
     *
     * <p>避免重复点击"构建字段血缘"导致 COLUMN_LINEAGE 记录累积，
     * 或与表唯一约束 UK_COLUMN_LINEAGE(CHILD_TABLE, CHILD_COLUMN, PARENT_TABLE, PARENT_COLUMN) 冲突。
     * 三个策略（FK 解析 → 命名推断 → 表关系展开）由 LineageBuilderService.buildAll 统一编排：
     * 同一字段对按 FK &gt; 已通过关系 &gt; 命名推断 优先级去重合并，仅保留最高优先级记录后批量落库；
     * 若后续任一步失败整体回滚。</p>
     *
     * @param owners 实际扫描的 schema 集合（已由 Controller.resolveOwners 解析，非空）
     * @return {fkParsed, namingInferred, expanded, owners, total}
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> rebuildAll(List<String> owners) {
        columnLineageDao.deleteAll();
        // 三层策略去重合并统一在 LineageBuilderService.buildAll 内完成（Layer 3 全局仅展开一次）
        return lineageBuilder.buildAll(owners);
    }

    // ==================== 委托：ImpactAnalysisService ====================

    /**
     * 委托 ImpactAnalysisService：预测字段变更影响范围
     */
    public Map<String, Object> predictColumnChangeImpact(String tableName, String columnName, String changeType) {
        return impactAnalysisService.predictColumnChangeImpact(tableName, columnName, changeType);
    }

    /**
     * 委托 ImpactAnalysisService：审核影响预测
     * @param detailId String 支持 "{聚合ID}#{明细idx}" 明细粒度，或纯数字聚合 ID（向后兼容）
     */
    public void reviewPrediction(String detailId, String status) {
        impactAnalysisService.reviewPrediction(detailId, status);
    }

    /**
     * 委托 ImpactAnalysisService：分页查询影响预测列表
     */
    public Map<String, Object> getPredictImpactPage(int pageNum, int pageSize, String status) {
        return impactAnalysisService.getPredictImpactPage(pageNum, pageSize, status);
    }

    // ==================== BFS 图遍历查询 ====================

    /**
     * 获取FieldDownstream。
     *
     * @param tableName String
     * @param columnName String
     * @param maxDepth int
     * @return List<Map<String, Object>> 结果列表
     */
    public List<Map<String, Object>> getFieldDownstream(String tableName, String columnName, int maxDepth) {
        if (maxDepth <= 0) {
            maxDepth = 3;
        }
        if (maxDepth > BFS_MAX_DEPTH) {
            maxDepth = BFS_MAX_DEPTH;
        }
        return bfsTraverse(tableName, columnName, maxDepth, DataGovernanceConstants.DIRECTION_DOWNSTREAM);
    }

    /**
     * 获取FieldUpstream。
     *
     * @param tableName String
     * @param columnName String
     * @param maxDepth int
     * @return List<Map<String, Object>> 结果列表
     */
    public List<Map<String, Object>> getFieldUpstream(String tableName, String columnName, int maxDepth) {
        if (maxDepth <= 0) {
            maxDepth = 3;
        }
        if (maxDepth > BFS_MAX_DEPTH) {
            maxDepth = BFS_MAX_DEPTH;
        }
        return bfsTraverse(tableName, columnName, maxDepth, DataGovernanceConstants.DIRECTION_UPSTREAM);
    }

    private List<Map<String, Object>> bfsTraverse(String tableName, String columnName,
                                                   int maxDepth, String direction) {
        List<Map<String, Object>> result = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        Queue<String[]> queue = new LinkedList<>();

        String rootKey = tableName + SEPARATOR + columnName;
        queue.add(new String[]{tableName, columnName, "0"});
        visited.add(rootKey);

        boolean isUpstream = DataGovernanceConstants.DIRECTION_UPSTREAM.equals(direction);

        while (!queue.isEmpty()) {
            String[] node = queue.poll();
            int depth = Integer.parseInt(node[2]);
            if (depth >= maxDepth) {
                continue;
            }
            List<ColumnLineage> neighbors;
            if (isUpstream) {
                neighbors = columnLineageDao.findUpstream(node[0], node[1]);
            } else {
                neighbors = columnLineageDao.findDownstream(node[0], node[1]);
            }
            if (neighbors == null) {
                continue;
            }
            for (ColumnLineage neighbor : neighbors) {
                String nextTb;
                String nextCol;
                if (isUpstream) {
                    nextTb = neighbor.getParentTable();
                    nextCol = neighbor.getParentColumn();
                } else {
                    nextTb = neighbor.getChildTable();
                    nextCol = neighbor.getChildColumn();
                }
                if (nextTb == null || nextCol == null) {
                    continue;
                }
                String nextKey = nextTb + SEPARATOR + nextCol;
                if (visited.contains(nextKey)) {
                    continue;
                }
                visited.add(nextKey);
                Map<String, Object> item = new HashMap<>();
                item.put(DataGovernanceConstants.TABLE_NAME, nextTb);
                item.put(DataGovernanceConstants.COLUMN_NAME, nextCol);
                item.put(DataGovernanceConstants.DEPTH, depth + 1);
                item.put("relationType", neighbor.getRelationType());
                item.put("confidence", neighbor.getConfidence());
                // 按方向透传表空间（避免前端显示为占位符"-"）
                String nextTablespace = isUpstream ? neighbor.getParentTablespace() : neighbor.getChildTablespace();
                item.put("tablespace", (nextTablespace != null && !nextTablespace.isEmpty()) ? nextTablespace : "UNKNOWN");
                // dataType / 字段锚点 在 COLUMN_LINEAGE 表中暂无持久化字段，先以合理占位返回
                // 后续若在 Entity 中补充了对应列，可直接改为 neighbor.getXxx()
                item.put("dataType", "");
                item.put("anchorRegistered", Boolean.FALSE);
                item.put("anchorKey", "");
                result.add(item);
                queue.add(new String[]{nextTb, nextCol, String.valueOf(depth + 1)});
            }
        }
        return result;
    }

    // ==================== Controller 兼容方法 ====================

    public List<Map<String, Object>> getTableColumnLineages(String tableName) {
        List<ColumnLineage> lineages = columnLineageDao.findByTable(tableName);
        return EntityConvertUtil.toMapList(lineages);
    }

    public void batchSaveColumnLineage(List<Map<String, Object>> lineages) {
        if (lineages == null || lineages.isEmpty()) return;
        columnLineageDao.batchInsert(lineages);
        log.info("批量保存字段血缘成功, 数量={}", lineages.size());
    }

    public void deleteColumnLineage(Long id) {
        columnLineageDao.deleteById(id);
        log.info("删除字段血缘成功, id={}", id);
    }
}
