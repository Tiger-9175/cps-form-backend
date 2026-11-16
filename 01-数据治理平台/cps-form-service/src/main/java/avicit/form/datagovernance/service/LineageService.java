package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.LineageAddRequest;
import avicit.form.datagovernance.dao.LineageDao;
import avicit.form.datagovernance.dao.QualityCheckDao;
import avicit.form.datagovernance.dao.RelationConfigDao;
import avicit.form.datagovernance.dao.TableBusinessMetaDao;
import avicit.form.datagovernance.common.DataGovernanceConstants;
import avicit.form.datagovernance.entity.FKConstraintInfo;
import avicit.form.datagovernance.entity.RelationConfig;
import avicit.form.datagovernance.entity.TableBusinessMeta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 血缘影响分析服务
 *
 * <p>功能描述：</p>
 * <ul>
 *   <li>血缘下游追踪</li>
 *   <li>血缘上游溯源</li>
 *   <li>血缘路径查询</li>
 *   <li>血缘影响统计分析</li>
 * </ul>
 *
 * <p>注意：Mapper XML 已使用 AS "双引号" 别名，Oracle 返回键名即为 camelCase，无需二次转换。</p>
 *
 * @author 系统生成
 * @since 2026-07-04
 */
@Service
@DS("lcqd")
public class LineageService implements ILineageService {

    private static final Logger log = LoggerFactory.getLogger(LineageService.class);

    @Autowired
    private LineageDao lineageDao;

    @Autowired
    private RelationConfigDao relationConfigDao;

    @Autowired
    private QualityCheckDao qualityCheckDao;

    @Autowired
    private TableBusinessMetaDao tableBusinessMetaDao;

    /**
     * 全库物理外键约束的进程内缓存（性能优化 2026-10）。
     *
     * <p>背景：{@code getFKConstraints(null)} 是 ALL_CONSTRAINTS / ALL_CONS_COLUMNS / ALL_TABLES
     * 的多路数据字典 JOIN，实测约 0.86s（本机，优化后）/ 约 2s（内网），
     * 而它仅用于「物理外键补充逻辑关系未覆盖的表间关系」。
     * 数据库物理外键约束变化极慢，因此做进程内 TTL 缓存，避免每次请求都重查字典。</p>
     *
     * <p>该列表为只读使用（调用方只遍历、不修改元素），故直接返回同一实例以避免拷贝开销。</p>
     */
    private volatile List<FKConstraintInfo> fkConstraintCache;

    /** 缓存写入时刻（毫秒） */
    private volatile long fkConstraintCacheAt;

    /** 缓存 TTL（秒），可用 data-governance.lineage.fk-cache-seconds 覆盖，默认 600（10 分钟） */
    @Value("${data-governance.lineage.fk-cache-seconds:600}")
    private long fkConstraintCacheSeconds = 600;

    /**
     * 获取所有已审批的关系列表
     *
     * @return 已审批关系列表
     */
    public List<Map<String, Object>> getApprovedRelations() {
        log.debug("获取所有 APPROVED 关系");
        return lineageDao.findApprovedRelations();
    }

    /**
     * 获取所有已审批的关系列表（增强版），附带最近一次抽样验证的匹配率和抽样时间
     *
     * <p>除 TABLE_RELATION_CONFIG 中 APPROVED 的逻辑关系外，还会合并数据库真实的物理外键约束
     * （来源 ALL_CONSTRAINTS CONSTRAINT_TYPE='R'，如建模平台配置并已落地的真实外键）。
     * 丢弃仅凭约定存证的逻辑血缘_TABLE_RELATION_CONFIG 无法识别、但物理外键确实存在的表间关系，
     * 避免"元数据工作台能看到、数据流向地图却看不到"的信息断层。</p>
     *
     * <p>合并约束：物理外键与逻辑关系按 (parent/child 表 + 列) 去重，逻辑关系（已审核）优先；
     * 仅补充逻辑关系未覆盖的真实物理外键。</p>
     *
     * @return 增强的关系列表（含 matchRate、lastSampled、isVerified 及物理外键）
     */
    public List<Map<String, Object>> getApprovedRelationsEnhanced() {
        log.debug("获取所有 APPROVED 关系（增强版）");
        List<Map<String, Object>> relations = lineageDao.findApprovedRelationsWithConfidence();

        // 去重：逻辑关系优先，物理外键仅补充未覆盖的表间关系
        Set<String> existingKeys = new HashSet<>();
        for (Map<String, Object> r : relations) {
            existingKeys.add(fkKey(r.get("parentTable"), r.get("childTable"),
                    r.get("parentColumn"), r.get("childColumn")));
        }

        Set<String> fkKeys = new HashSet<>();
        // 性能优化 2026-10：改走带 TTL 的进程内缓存（全库字典 JOIN 约 0.86s/次，物理外键变化极慢）
        List<FKConstraintInfo> fkList = getFkConstraintsCached();
        // 「表名(大写) → 数仓分层」映射：惰性构建，仅在确有需补充的物理外键时才查询一次，
        // 用以替代原先对每条外键调用两次 layerTypeOf 造成的 2N 次单表查询（N+1 消除）。
        Map<String, String> layerTypeMap = null;
        for (FKConstraintInfo fk : fkList) {
            if (fk == null || fk.getParentTable() == null || fk.getChildTable() == null) continue;
            String key = fkKey(fk.getParentTable(), fk.getChildTable(),
                    fk.getParentColumn(), fk.getChildColumn());
            if (!existingKeys.contains(key) && !fkKeys.contains(key)) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", null);
                m.put("childTable", fk.getChildTable().trim().toUpperCase());
                m.put("childTablespace", fk.getTablespace());
                m.put("childColumn", fk.getChildColumn() != null ? fk.getChildColumn().trim().toUpperCase() : "");
                m.put("parentTable", fk.getParentTable().trim().toUpperCase());
                m.put("parentTablespace", fk.getTablespace());
                m.put("parentColumn", fk.getParentColumn() != null ? fk.getParentColumn().trim().toUpperCase() : "");
                m.put("confidence", 100);            // 物理外键为数据库强约束，置信度最高
                m.put("source", "FK_CONSTRAINT");    // 标识来自真实外键约束
                m.put("status", "APPROVED");
                m.put("matchRate", 100);
                m.put("lastSampled", null);
                m.put("isVerified", 1);
                if (layerTypeMap == null) {
                    layerTypeMap = loadLayerTypeMap();
                }
                m.put("childLayerType", layerTypeMap.getOrDefault(fk.getChildTable().trim().toUpperCase(), ""));
                m.put("parentLayerType", layerTypeMap.getOrDefault(fk.getParentTable().trim().toUpperCase(), ""));
                relations.add(m);
                fkKeys.add(key);
            }
        }
        return relations;
    }

    /**
     * 取全库物理外键约束（带进程内 TTL 缓存）。
     *
     * <p>该查询是对 Oracle 数据字典 ALL_CONSTRAINTS / ALL_CONS_COLUMNS / ALL_TABLES 的多路 JOIN，
     * 单次成本约 0.86s（本机）/ 约 2s（内网），且与返回行数关系不大；
     * 而数据库物理外键约束变化极慢 ⇒ 做 TTL 缓存。
     * TTL 由 {@code data-governance.lineage.fk-cache-seconds} 控制，默认 600 秒。</p>
     *
     * <p>缓存未命中时用 double-check + synchronized 防止并发重复查库（缓存穿透）。</p>
     *
     * @return 物理外键约束列表（只读使用；永不为 null）
     */
    private List<FKConstraintInfo> getFkConstraintsCached() {
        List<FKConstraintInfo> cached = this.fkConstraintCache;
        long ttlMillis = this.fkConstraintCacheSeconds * 1000L;
        long now = System.currentTimeMillis();
        if (cached != null && (now - this.fkConstraintCacheAt) < ttlMillis) {
            return cached;
        }
        synchronized (this) {
            long now2 = System.currentTimeMillis();
            if (this.fkConstraintCache != null && (now2 - this.fkConstraintCacheAt) < ttlMillis) {
                return this.fkConstraintCache;
            }
            List<FKConstraintInfo> fresh = qualityCheckDao.getFKConstraints(null);
            if (fresh == null) {
                fresh = new ArrayList<>();
            }
            this.fkConstraintCache = fresh;
            this.fkConstraintCacheAt = now2;
            log.debug("物理外键约束缓存已刷新：{} 条（TTL={}s）", fresh.size(), this.fkConstraintCacheSeconds);
            return fresh;
        }
    }

    /**
     * 表间关系的去重键（父表|子表|父列|子列），空值统一为 null 字符串保证一致性。
     */
    private String fkKey(Object parentTable, Object childTable, Object parentColumn, Object childColumn) {
        return String.valueOf(parentTable) + "|" + String.valueOf(childTable)
                + "|" + String.valueOf(parentColumn) + "|" + String.valueOf(childColumn);
    }

    /**
     * 一次性载入「表名(大写) → 数仓分层」映射，替代逐表调用 {@code findByTableName} 的 N+1 查询。
     *
     * <p>复用 {@link TableBusinessMetaDao#findAll()}：单条 SQL 全量返回，其结果集已通过
     * {@code COALESCE(t.LAYER_TYPE, '')} 保证 layerType 非空。键统一先 trim 再转大写
     * （Oracle 表名大写；逻辑关系侧记录的值大小写可能不一致）。查询失败时返回空 Map，
     * 调用方 {@code getOrDefault} 回退为空串，行为与旧实现一致。</p>
     *
     * @return 表名(大写) 到 数仓分层 的映射；异常时返回空 Map
     */
    private Map<String, String> loadLayerTypeMap() {
        Map<String, String> map = new HashMap<>();
        try {
            List<TableBusinessMeta> allMetas = tableBusinessMetaDao.findAll();
            if (allMetas == null) {
                return map;
            }
            for (TableBusinessMeta meta : allMetas) {
                if (meta == null || meta.getTableName() == null) {
                    continue;
                }
                String key = meta.getTableName().trim().toUpperCase();
                String layerType = meta.getLayerType();
                map.put(key, layerType == null ? "" : layerType);
            }
        } catch (Exception e) {
            log.warn("载入表分层映射失败，layerType 将回退为空串: {}", e.getMessage());
            return new HashMap<>();
        }
        return map;
    }

    /**
     * 血缘下游追踪
     *
     * <p>查询指定表的下游依赖表（即哪些表依赖于该表）。</p>
     *
     * @param tableName 起始表名
     * @param maxDepth 最大递归深度
     * @return 下游血缘节点列表
     */
    public List<Map<String, Object>> getLineageDownstream(String tableName, int maxDepth) {
        log.info("血缘下游追踪: tableName={}, maxDepth={}", tableName, maxDepth);
        return lineageDao.findDownstreamLineage(tableName, maxDepth);
    }

    /**
     * 血缘上游溯源
     *
     * <p>查询指定表的上游依赖表（即该表依赖于哪些表）。</p>
     *
     * @param tableName 起始表名
     * @param maxDepth 最大递归深度
     * @return 上游血缘节点列表
     */
    public List<Map<String, Object>> getLineageUpstream(String tableName, int maxDepth) {
        log.info("血缘上游溯源: tableName={}, maxDepth={}", tableName, maxDepth);
        return lineageDao.findUpstreamLineage(tableName, maxDepth);
    }

    /**
     * 血缘查询（通用入口）
     *
     * <p>根据方向参数自动路由到下游追踪或上游溯源。</p>
     *
     * @param tableName 起始表名
     * @param direction 方向（upstream=上游，downstream=下游）
     * @param maxDepth 最大递归深度
     * @return 血缘节点列表
     */
    public List<Map<String, Object>> getLineage(String tableName, String direction, int maxDepth) {
        log.info("血缘查询: tableName={}, direction={}, maxDepth={}", tableName, direction, maxDepth);
        if (DataGovernanceConstants.DIRECTION_UPSTREAM.equalsIgnoreCase(direction)) {
            return lineageDao.findUpstreamLineage(tableName, maxDepth);
        }
        return lineageDao.findDownstreamLineage(tableName, maxDepth);
    }

    /**
     * 血缘路径列表查询
     *
     * @param tableName 起始表名
     * @param direction 方向（upstream=上游，downstream=下游）
     * @param maxDepth 最大递归深度
     * @return 血缘路径列表
     */
    public List<Map<String, Object>> getLineagePaths(String tableName, String direction, int maxDepth) {
        log.info("血缘路径查询: tableName={}, direction={}, maxDepth={}", tableName, direction, maxDepth);
        if (DataGovernanceConstants.DIRECTION_UPSTREAM.equalsIgnoreCase(direction)) {
            return lineageDao.findUpstreamPaths(tableName, maxDepth);
        }
        return lineageDao.findDownstreamPaths(tableName, maxDepth);
    }

    /**
     * 血缘路径查询（Controller 兼容别名）
     */
    public List<Map<String, Object>> getPaths(String tableName, String direction, int maxDepth) {
        return getLineagePaths(tableName, direction, maxDepth);
    }

    /**
     * 血缘影响统计
     *
     * <p>统计指定表的血缘影响范围，包括受影响表数量、最大深度、跨表空间数、是否有环等。</p>
     *
     * @param tableName 起始表名
     * @param direction 方向（upstream/downstream）
     * @param maxDepth 最大递归深度（默认10）
     * @return 统计结果，包含affectedTableCount、maxDepth、crossSpaceCount、hasCycle、totalNodes等
     */
    public Map<String, Object> getLineageStats(String tableName, String direction, int maxDepth) {
        log.info("血缘统计: tableName={}, direction={}, maxDepth={}", tableName, direction, maxDepth);
        Map<String, Object> stats = new HashMap<>();
        stats.put("tableName", tableName);
        stats.put("direction", direction);
        stats.put("queryDepth", maxDepth);

        if (DataGovernanceConstants.DIRECTION_UPSTREAM.equalsIgnoreCase(direction)) {
            // 上游统计
            List<Map<String, Object>> upstreamNodes = lineageDao.findUpstreamLineage(tableName, maxDepth);
            stats.put("affectedTableCount", countUniqueTables(upstreamNodes, tableName));
            stats.put("maxDepth", maxDepth(upstreamNodes));
            stats.put("crossSpaceCount", countCrossSpaces(upstreamNodes));
            stats.put("hasCycle", hasCycle(upstreamNodes));
            stats.put("totalNodes", upstreamNodes.size());
        } else {
            // 下游统计
            List<Map<String, Object>> downstreamNodes = lineageDao.findDownstreamLineage(tableName, maxDepth);
            stats.put("affectedTableCount", countUniqueTables(downstreamNodes, tableName));
            stats.put("maxDepth", maxDepth(downstreamNodes));
            stats.put("crossSpaceCount", countCrossSpaces(downstreamNodes));
            stats.put("hasCycle", hasCycle(downstreamNodes));
            stats.put("totalNodes", downstreamNodes.size());
        }

        return stats;
    }

    /**
     * 统计唯一表数量（排除起始表）
     *
     * @param nodes 血缘节点列表
     * @param startTable 起始表名
     * @return 唯一表数量
     */
    private int countUniqueTables(List<Map<String, Object>> nodes, String startTable) {
        Set<String> tables = nodes.stream()
            .map(n -> String.valueOf(n.getOrDefault("tableName", "")))
            .collect(Collectors.toSet());
        tables.remove(startTable);
        return tables.size();
    }

    /**
     * 获取最大深度
     *
     * @param nodes 血缘节点列表
     * @return 最大深度值
     */
    private int maxDepth(List<Map<String, Object>> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return 0;
        }
        return nodes.stream()
            .filter(n -> n != null && n.get("depth") != null)
            .mapToInt(n -> Number.class.isInstance(n.get("depth"))
                ? ((Number) n.get("depth")).intValue() : 0)
            .max().orElse(0);
    }

    /**
     * 统计跨表空间数量
     *
     * @param nodes 血缘节点列表
     * @return 跨表空间数（表空间数-1）
     */
    private int countCrossSpaces(List<Map<String, Object>> nodes) {
        Set<String> spaces = nodes.stream()
            .map(n -> String.valueOf(n.getOrDefault("tablespace", "")))
            .filter(s -> !s.isEmpty())
            .collect(Collectors.toSet());
        return spaces.size() > 1 ? spaces.size() - 1 : 0;
    }

    /**
     * 检查是否存在环
     *
     * @param nodes 血缘节点列表
     * @return true-存在环，false-不存在环
     */
    private boolean hasCycle(List<Map<String, Object>> nodes) {
        return nodes.stream().anyMatch(n ->
            Boolean.TRUE.equals(n.get(DataGovernanceConstants.IS_CYCLE))
                || DataGovernanceConstants.STRING_ONE.equals(String.valueOf(n.get(DataGovernanceConstants.IS_CYCLE)))
        );
    }

    // ========== Controller 兼容方法 ==========

    public List<Map<String, Object>> getLineageGraph(String tableName, String columnName, String direction) {
        return getLineage(tableName, direction != null ? direction : "both", 5);
    }

    /**
     * 获取LineageGraphAsMap。
     *
     * @param tableName String
     * @param tablespace String
     * @param direction String
     *
     * @return Map<String, Object> 结果键值对
     */
    public Map<String, Object> getLineageGraphAsMap(String tableName, String tablespace, String direction) {
        List<Map<String, Object>> nodes = getLineage(tableName, direction != null ? direction : "both", 5);
        Map<String, Object> result = new HashMap<>();
        result.put("nodes", nodes);
        result.put("edges", new ArrayList<>());
        return result;
    }

    public List<Map<String, Object>> getLineageList(String tableName, String columnName) {
        return getLineageGraph(tableName, columnName, "all");
    }

    public void addLineage(Map<String, Object> body) {
        RelationConfig entity = new RelationConfig();
        entity.setParentTable((String) body.get("sourceTable"));
        entity.setChildTable((String) body.get("targetTable"));
        entity.setParentTablespace((String) body.get("sourceTablespace"));
        entity.setChildTablespace((String) body.get("targetTablespace"));
        entity.setRelationType((String) body.get("relationType"));
        entity.setDescription((String) body.get("remark"));
        relationConfigDao.insert(entity);
        log.info("添加血缘关系成功");
    }

    /**
     * 添加血缘关系（DTO 重载）。
     * <p>将 DTO 转为 Map 后委托给原 Map 方法，保持原业务逻辑不变。</p>
     *
     * @param request 血缘关系新增请求 DTO
     */
    public void addLineage(LineageAddRequest request) {
        // 将 DTO 转为 Map，保持与原 Map 方法一致的键
        Map<String, Object> body = new HashMap<>();
        if (request != null) {
            body.put("sourceTable", request.getSourceTable());
            body.put("targetTable", request.getTargetTable());
            body.put("sourceTablespace", request.getSourceTablespace());
            body.put("targetTablespace", request.getTargetTablespace());
            body.put("relationType", request.getRelationType());
            body.put("remark", request.getRemark());
            body.put("operator", request.getOperator());
        }
        addLineage(body);
    }

    /**
     * 删除Lineage。
     *
     * @param id Long
     */
    public void deleteLineage(Long id) {
        relationConfigDao.updateStatus(id, "DELETED");
        log.info("删除血缘关系成功, id={}", id);
    }

}
