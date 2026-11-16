package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.ColumnLineageDao;
import avicit.form.datagovernance.dao.OracleMetaDao;
import avicit.form.datagovernance.dao.RelationConfigDao;
import avicit.form.datagovernance.common.DataGovernanceConstants;
import avicit.form.datagovernance.entity.FKConstraintInfo;
import avicit.form.datagovernance.entity.OracleColumnPatternInfo;
import avicit.form.datagovernance.entity.RelationConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 字段血缘构建领域服务
 * 通过三层策略构建字段级血缘关系：
 * Layer 1: FK约束解析（置信度 0.95）——数据库真实外键，权威信号，不受阈值约束
 * Layer 2: 命名推断（置信度 0.7）——弱信号
 * Layer 3: 表关系展开（置信度 0.85）——仅展开"关系管理"中状态为已通过(APPROVED)的关系，人工确认，不受阈值约束
 *
 * <p>全量构建（buildAll）执行顺序严格为 Layer1 → Layer2 → Layer3；
 * 同一字段对（childTable|childColumn|parentTable|parentColumn）按
 * FK &gt; 已通过关系 &gt; 命名推断 优先级去重合并后才批量落库，
 * 避免命中唯一约束 UK_COLUMN_LINEAGE（ORA-00001）导致整个事务回滚。</p>
 *
 * @author Data Governance Team
 */
@Service
@DS("lcqd")
public class LineageBuilderService {

    private static final Logger log = LoggerFactory.getLogger(LineageBuilderService.class);

    /** 记录来源标记：FK 约束解析 */
    private static final String ORIGIN_FK = "fk";
    /** 记录来源标记：命名推断 */
    private static final String ORIGIN_NAMING = "naming";
    /** 记录来源标记：已通过关系展开 */
    private static final String ORIGIN_EXPANDED = "expanded";

    @Autowired
    private ColumnLineageDao columnLineageDao;

    @Autowired
    private OracleMetaDao oracleMetaDao;

    @Autowired
    private RelationConfigDao relationConfigDao;

    // ==================== Layer 1: FK约束解析（置信度 0.95，权威信号，不受阈值约束） ====================

    /**
     * 收集 FK 约束解析的血缘候选记录（不落库）。
     *
     * <p>数据源为 Oracle 真实外键元数据（ALL_CONSTRAINTS / ALL_CONS_COLUMNS），
     * 属于"数据库真实外键关系"，不参与置信度阈值过滤，直接作为高置信（0.95）记录。</p>
     *
     * @param owner Oracle schema/Owner
     * @return 候选血缘记录列表
     */
    private List<Map<String, Object>> collectFKConstraints(String owner) {
        List<FKConstraintInfo> fkList = columnLineageDao.parseFKConstraints(owner);
        if (fkList == null || fkList.isEmpty()) {
            return Collections.emptyList();
        }
        List<Map<String, Object>> toInsert = new ArrayList<>();
        for (FKConstraintInfo fk : fkList) {
            Map<String, Object> rec = new HashMap<>();
            rec.put("childTable", fk.getChildTable());
            rec.put("childColumn", fk.getChildColumn());
            rec.put("parentTable", fk.getParentTable());
            rec.put("parentColumn", fk.getParentColumn());
            rec.put("relationType", "FK");
            rec.put("confidence", 0.95);
            rec.put("source", DataGovernanceConstants.SOURCE_FK_CONSTRAINT);
            toInsert.add(rec);
        }
        return toInsert;
    }

    /**
     * 业务方法：parseFKConstraints。独立触发 Layer 1（仅收集 FK 候选并批量落库）。
     *
     * @param owner String
     * @return int 影响行数或计数
     */
    @Transactional(rollbackFor = Exception.class)
    public int parseFKConstraints(String owner) {
        return insertRecords(collectFKConstraints(owner), "FK约束解析");
    }

    // ==================== Layer 2: 命名推断（V2.0：并行批量加载PK，消除N+1查询） ====================

    /**
     * 收集命名推断的血缘候选记录（不落库）。
     *
     * <p>依据列名约定（列名以 {@link DataGovernanceConstants#ID_SUFFIX} 结尾）推断关联表，
     * 并以候选表真实主键存在性作为强校验，命中后生成弱信号（置信度 0.7）记录。</p>
     *
     * @param owner Oracle schema/Owner
     * @return 候选血缘记录列表
     */
    private List<Map<String, Object>> collectNamingInferred(String owner) {
        List<OracleColumnPatternInfo> cols = oracleMetaDao.getAllColumnsLikePattern(owner, "%" + DataGovernanceConstants.ID_SUFFIX);
        if (cols == null || cols.isEmpty()) {
            return Collections.emptyList();
        }

        // 第一步：收集所有候选 inferredTable，并保留有效列（childTb/childCol/inferredTable）
        List<Map<String, Object>> validCols = new ArrayList<>();
        for (OracleColumnPatternInfo col : cols) {
            String childTb = col.getTableName();
            String childCol = col.getColumnName();
            if (childTb == null || childCol == null || !childCol.endsWith(DataGovernanceConstants.ID_SUFFIX)) {
                continue;
            }
            String inferredTable = childCol.substring(0, childCol.length() - DataGovernanceConstants.ID_SUFFIX.length());
            Map<String, Object> entry = new HashMap<>();
            entry.put("childTb", childTb);
            entry.put("childCol", childCol);
            entry.put("inferredTable", inferredTable);
            validCols.add(entry);
        }

        // 第二步：一次批量取该 owner 下所有表的主键列，内存里按 POSITION 升序取每表「首个主键列」。
        // 性能优化 2026-10：替代原先对每个候选表各发一次 getPrimaryKeyColumn 的 N 次字典查询
        // （原实现虽用 CompletableFuture 并行，但仍受线程池/连接池限制，候选表多时累计耗时明显）。
        // 语义保持：仍以「该表存在主键」为强校验；取不到的表现在仍取不到（不填默认值）。
        Map<String, String> pkCache = new HashMap<>();
        try {
            List<Map<String, Object>> pkRows = oracleMetaDao.getPrimaryKeyColumnsByOwner(owner);
            if (pkRows != null) {
                for (Map<String, Object> r : pkRows) {
                    if (r == null) {
                        continue;
                    }
                    Object tbObj = r.get("tableName");
                    Object colObj = r.get("columnName");
                    if (tbObj == null || colObj == null) {
                        continue;
                    }
                    // 语句已按 (TABLE_NAME, POSITION) 升序返回 ⇒ putIfAbsent 得到的即「首个主键列」
                    pkCache.putIfAbsent(tbObj.toString(), colObj.toString());
                }
            }
        } catch (Exception e) {
            log.warn("collectNamingInferred: 批量查询主键列失败，本次不生成命名推断血缘 (owner={}): {}",
                    owner, e.getMessage());
        }

        // 第三步：根据缓存PK构建血缘记录
        List<Map<String, Object>> toInsert = new ArrayList<>();
        for (Map<String, Object> entry : validCols) {
            String childTb = (String) entry.get("childTb");
            String childCol = (String) entry.get("childCol");
            String inferredTable = (String) entry.get("inferredTable");
            String pk = pkCache.get(inferredTable);
            if (pk == null) {
                continue;
            }
            Map<String, Object> rec = new HashMap<>();
            rec.put("childTable", childTb);
            rec.put("childColumn", childCol);
            rec.put("parentTable", inferredTable);
            rec.put("parentColumn", pk);
            rec.put("relationType", "IMPLICIT");
            rec.put("confidence", 0.7);
            rec.put("source", "AUTO_PARSE");
            toInsert.add(rec);
        }
        return toInsert;
    }

    /**
     * 业务方法：inferByNaming。独立触发 Layer 2（仅收集命名候选并批量落库）。
     *
     * @param owner String
     * @return int 影响行数或计数
     */
    @Transactional(rollbackFor = Exception.class)
    public int inferByNaming(String owner) {
        return insertRecords(collectNamingInferred(owner), "命名推断");
    }

    // ==================== Layer 3: 表关系展开（仅"已通过"关系；人工确认信号，不受阈值约束） ====================

    /**
     * 收集"关系管理-已通过"表关系的血缘候选记录（不落库）。
     *
     * <p>仅展开状态为 APPROVED（已通过）的关系：这些关系已经人工/流程确认，属于权威信号，
     * 不参与置信度阈值过滤；置信度沿用配置值，无配置时视为完全确认（1.0）。全局仅需执行一次。</p>
     *
     * @return 候选血缘记录列表
     */
    private List<Map<String, Object>> collectExpandedFromApproved() {
        List<RelationConfig> relations = relationConfigDao.selectByStatus(DataGovernanceConstants.RELATION_STATUS_APPROVED);
        if (relations == null || relations.isEmpty()) {
            return Collections.emptyList();
        }

        List<Map<String, Object>> toInsert = new ArrayList<>();
        for (RelationConfig rel : relations) {
            String childTb = rel.getChildTable();
            String parentTb = rel.getParentTable();
            String childCol = rel.getChildColumn();
            String parentCol = rel.getParentColumn();
            if (childTb == null || parentTb == null || childCol == null || parentCol == null) {
                continue;
            }
            Double relConf = rel.getConfidence();
            Map<String, Object> rec = new HashMap<>();
            rec.put("childTable", childTb);
            rec.put("childColumn", childCol);
            rec.put("parentTable", parentTb);
            rec.put("parentColumn", parentCol);
            rec.put("childTablespace", rel.getChildTablespace());
            rec.put("parentTablespace", rel.getParentTablespace());
            rec.put("relationType", "DERIVED");
            // 已通过关系：人工确认，不受置信度阈值约束（有配置置信度则沿用，缺省视为 1.0）
            rec.put("confidence", (relConf != null && relConf > 0) ? relConf : 1.0);
            rec.put("source", "AUTO_PARSE");
            toInsert.add(rec);
        }
        return toInsert;
    }

    /**
     * 业务方法：expandFromTableRelations。独立触发 Layer 3（仅收集"已通过"关系并批量落库）。
     *
     * @return int 影响行数或计数
     */
    @Transactional(rollbackFor = Exception.class)
    public int expandFromTableRelations() {
        return insertRecords(collectExpandedFromApproved(), "表关系展开");
    }

    // ==================== 全量构建字段血缘（三层策略去重合并，单次批量落库） ====================

    /**
     * 全量重建字段血缘（单事务内执行，失败整体回滚）。
     *
     * <p>三层策略：</p>
     * <ol>
     *   <li>FK 约束解析——数据库真实外键（权威，置信度 0.95），<b>不受阈值约束</b>；</li>
     *   <li>命名推断——ID 后缀 + 主键存在性（弱信号，置信度 0.7）；</li>
     *   <li>表关系展开——仅"关系管理"中状态为“已通过”(APPROVED) 的关系（人工确认，权威），
     *       <b>不受阈值约束</b>，全局仅展开一次。</li>
     * </ol>
     *
     * <p>执行顺序严格为 1 → 2 → 3；同一字段对（childTable|childColumn|parentTable|parentColumn）按
     * FK &gt; 已通过关系 &gt; 命名推断 的优先级合并去重，仅保留最高优先级记录后统一批量插入，
     * 避免命中唯一约束 UK_COLUMN_LINEAGE（ORA-00001）导致构建失败。</p>
     *
     * @param owners 实际扫描的 schema 集合
     * @return {fkParsed, namingInferred, expanded, owners, total}
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> buildAll(List<String> owners) {
        if (owners == null || owners.isEmpty()) {
            owners = Collections.emptyList();
        }
        Map<String, Map<String, Object>> merged = new LinkedHashMap<>();
        Map<String, String> origin = new HashMap<>();
        int fk = 0, naming = 0, expanded = 0;

        // Layer 1：FK 约束解析（owner 维度，权威信号，不受阈值约束）
        for (String owner : owners) {
            for (Map<String, Object> rec : collectFKConstraints(owner)) {
                String k = dedupKey(rec);
                if (merged.putIfAbsent(k, rec) == null) {
                    origin.put(k, ORIGIN_FK);
                    fk++;
                }
            }
        }

        // Layer 2：命名推断（owner 维度，弱信号，仅补充高层级未命中的记录）
        for (String owner : owners) {
            for (Map<String, Object> rec : collectNamingInferred(owner)) {
                String k = dedupKey(rec);
                if (origin.get(k) == null) {
                    merged.put(k, rec);
                    origin.put(k, ORIGIN_NAMING);
                    naming++;
                }
            }
        }

        // Layer 3：表关系展开（"已通过"关系，全局仅一次，人工确认权威信号，不受阈值约束；
        //           覆盖命名推断弱信号，不覆盖真实外键）
        for (Map<String, Object> rec : collectExpandedFromApproved()) {
            String k = dedupKey(rec);
            String o = origin.get(k);
            if (o == null) {
                merged.put(k, rec);
                origin.put(k, ORIGIN_EXPANDED);
                expanded++;
            } else if (ORIGIN_NAMING.equals(o)) {
                // 同对字段已被命名推断的弱信号占用：升级为人工确认的"已通过"关系
                merged.put(k, rec);
                origin.put(k, ORIGIN_EXPANDED);
                naming--;
                expanded++;
            }
            // o == FK：同对字段保留数据库真实外键记录（权威最高）
        }

        int total = merged.size();
        if (total > 0) {
            columnLineageDao.batchInsert(new ArrayList<>(merged.values()));
        }
        log.info("字段血缘三层策略重建完成: FK={}, 命名推断={}, 已通过关系展开={}, 去重合计={}", fk, naming, expanded, total);

        Map<String, Object> result = new HashMap<>();
        result.put("fkParsed", fk);
        result.put("namingInferred", naming);
        result.put("expanded", expanded);
        result.put("owners", owners);
        result.put("total", total);
        return result;
    }

    // ==================== 公共工具 ====================

    /**
     * 记录去重键：childTable|childColumn|parentTable|parentColumn，
     * 与 COLUMN_LINEAGE 唯一约束 UK_COLUMN_LINEAGE 的列组合保持一致。
     */
    private String dedupKey(Map<String, Object> rec) {
        return String.valueOf(rec.get("childTable")) + "|" + rec.get("childColumn")
                + "|" + rec.get("parentTable") + "|" + rec.get("parentColumn");
    }

    /** 批量落库并返回条数 */
    private int insertRecords(List<Map<String, Object>> recs, String logLabel) {
        if (recs == null || recs.isEmpty()) {
            return 0;
        }
        columnLineageDao.batchInsert(recs);
        log.info("{}完成: {} 条", logLabel, recs.size());
        return recs.size();
    }
}