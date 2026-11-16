package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.TableBusinessMetaDao;
import avicit.form.datagovernance.dao.WarehouseLineageDao;
import avicit.form.datagovernance.entity.TableBusinessMeta;
import avicit.form.datagovernance.entity.WarehouseLineage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 数仓分层血缘服务
 *
 * <p>Phase-D 核心服务，提供：
 * <ul>
 *   <li>SQL 静态解析 — 从 INSERT INTO ... SELECT 中提取表级+列级血缘映射</li>
 *   <li>血缘 CRUD 管理 — 增删改查、批量导入、人工校正</li>
 *   <li>影响分析 — 基于血缘图的下游影响范围评估</li>
 *   <li>溯源分析 — 沿血缘图向上追溯数据来源</li>
 * </ul></p>
 *
 * @author datagovernance Team
 * @since 2026-08-02
 */
@Service
@DS("lcqd")
public class WarehouseLineageService {

    private static final Logger log = LoggerFactory.getLogger(WarehouseLineageService.class);

    @Autowired
    private WarehouseLineageDao warehouseLineageDao;

    @Autowired
    private TableBusinessMetaDao tableBusinessMetaDao;

    // ====== 正则：SQL 解析 ======

    /**
     * INSERT INTO target_table (col1, col2, ...)
     * SELECT source_col1, source_col2, ...
     * FROM source_table
     *
     * 分组：
     *   1 — 目标表名
     *   2 — 目标列列表（逗号分隔）
     *   3 — SELECT 列列表（逗号分隔，截止到 FROM）
     *   4 — 源表名（FROM 后的第一个表）
     */
    private static final Pattern INSERT_COLUMN_PATTERN = Pattern.compile(
            "INSERT\\s+(?:INTO|OVERWRITE\\s+TABLE)\\s+(\\w+)\\s*\\(([^)]+)\\)\\s*" +
            "(?:(?:PARTITION\\s*\\([^)]+\\))\\s*)?" +
            "SELECT\\s+(.+?)\\s+FROM\\s+(\\w+)",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    /**
     * INSERT INTO target_table
     * SELECT * | col1, col2, ...
     * FROM source_table
     *
     * 无列清单的简化版（表级血缘，不提取列映射）
     */
    private static final Pattern INSERT_TABLE_PATTERN = Pattern.compile(
            "INSERT\\s+(?:INTO|OVERWRITE\\s+TABLE)\\s+(\\w+)\\s+SELECT\\s+.+?\\s+FROM\\s+(\\w+)",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    /**
     * 清理 SELECT 子句中非列名的干扰内容（函数、别名、常量等）
     * 提取最内层的列引用
     */
    private static final Pattern CLEAN_COLUMN_PATTERN = Pattern.compile(
            "AS\\s+\\w+|\\s+(?:CASE|WHEN|THEN|ELSE|END|NULL|CAST|COALESCE|NVL|TRUNC|TO_CHAR|TO_DATE|TO_NUMBER|SUBSTR|UPPER|LOWER|CONCAT|\\|\\|)[^,]*",
            Pattern.CASE_INSENSITIVE
    );

    // ====== 血缘 CRUD ======

    /**
     * 获取所有有效血缘
     */
    public List<WarehouseLineage> getAllLineage() {
        log.debug("获取所有血缘");
        return warehouseLineageDao.findAll();
    }

    /**
     * 按ID查询
     */
    public WarehouseLineage getLineageById(Long id) {
        return warehouseLineageDao.findById(id);
    }

    /**
     * 按表名查询上游血缘（该表依赖哪些上游表）
     *
     * @param tableName 表名
     * @return 上游血缘列表
     */
    public List<WarehouseLineage> getUpstreamLineage(String tableName) {
        log.debug("查询上游血缘, tableName={}", tableName);
        return warehouseLineageDao.findByTargetTable(tableName.toUpperCase());
    }

    /**
     * 按表名查询下游血缘（该表被哪些下游表引用）
     *
     * @param tableName 表名
     * @return 下游血缘列表
     */
    public List<WarehouseLineage> getDownstreamLineage(String tableName) {
        log.debug("查询下游血缘, tableName={}", tableName);
        return warehouseLineageDao.findBySourceTable(tableName.toUpperCase());
    }

    /**
     * 按分层编码查询血缘
     */
    public List<WarehouseLineage> getLineageByLayer(String layerCode) {
        return warehouseLineageDao.findByLayer(layerCode);
    }

    /**
     * 按来源类型查询（AUTO_PARSE / MANUAL 等）
     */
    public List<WarehouseLineage> getLineageBySource(String source) {
        return warehouseLineageDao.findBySource(source);
    }

    /**
     * 新增血缘（人工配置）
     */
    public void createLineage(WarehouseLineage record) {
        log.info("新增血缘, {} → {}", record.getSourceTable(), record.getTargetTable());
        record.setSource("MANUAL");
        record.setConfidence(1.0);
        record.setIsValid(1);
        record.setIsVerified(0);
        enrichLayers(record);
        warehouseLineageDao.insert(record);
    }

    /**
     * 更新血缘
     */
    public void updateLineage(WarehouseLineage record) {
        log.info("更新血缘, id={}", record.getId());
        enrichLayers(record);
        warehouseLineageDao.update(record);
    }

    /**
     * 软删除血缘
     */
    public void invalidateLineage(Long id) {
        log.info("软删除血缘, id={}", id);
        warehouseLineageDao.invalidate(id);
    }

    /**
     * 标记已验证
     */
    public void verifyLineage(Long id) {
        log.info("验证血缘, id={}", id);
        warehouseLineageDao.verify(id);
    }

    /**
     * 硬删除血缘
     */
    public void deleteLineage(Long id) {
        log.info("硬删除血缘, id={}", id);
        warehouseLineageDao.delete(id);
    }

    // ====== SQL 自动解析采集 ======

    /**
     * 从 SQL 脚本解析并保存血缘关系
     *
     * <p>解析 INSERT INTO ... SELECT 语句，提取：
     * <ul>
     *   <li>表级血缘：源表 → 目标表</li>
     *   <li>列级映射：源列 → 目标列（按 SELECT 顺序一一对应）</li>
     *   <li>分层信息：自动查询 DG_TABLE_BUSINESS_META 获取 layerType</li>
     * </ul></p>
     *
     * @param sql      SQL 脚本（可包含多条 INSERT 语句）
     * @param taskName ETL 任务名称（可选）
     * @return 解析结果摘要
     */
    public ParseResult parseAndSaveLineage(String sql, String taskName) {
        log.info("SQL 血缘解析, taskName={}, sql长度={}", taskName, sql == null ? 0 : sql.length());

        ParseResult result = new ParseResult();

        if (sql == null || sql.trim().isEmpty()) {
            result.setSuccess(false);
            result.setSummary("SQL为空，无法解析");
            return result;
        }

        // 按分号拆分多条 SQL
        String[] statements = sql.split(";");
        List<WarehouseLineage> parsedList = new ArrayList<>();
        int tableLevelCount = 0;
        int columnLevelCount = 0;

        for (String stmt : statements) {
            stmt = stmt.trim();
            if (stmt.isEmpty()) continue;

            // 1. 先尝试列级解析（INSERT INTO t(c1,c2) SELECT x1,x2 FROM s）
            List<WarehouseLineage> columnResults = parseColumnLevelLineage(stmt, taskName);
            if (!columnResults.isEmpty()) {
                parsedList.addAll(columnResults);
                columnLevelCount += columnResults.size();
                continue;
            }

            // 2. 降级到表级解析（INSERT INTO t SELECT ... FROM s，无列清单）
            WarehouseLineage tableResult = parseTableLevelLineage(stmt, taskName);
            if (tableResult != null) {
                parsedList.add(tableResult);
                tableLevelCount++;
            }
        }

        // 批量去重入库
        int savedCount = 0;
        for (WarehouseLineage lineage : parsedList) {
            try {
                // 检查是否已存在（按源表+目标表+任务名去重）
                int existing = warehouseLineageDao.countByKey(
                        lineage.getSourceTable(), lineage.getTargetTable(), lineage.getTaskName());
                if (existing > 0) {
                    log.debug("血缘已存在，跳过: {} → {}", lineage.getSourceTable(), lineage.getTargetTable());
                    continue;
                }
                warehouseLineageDao.insert(lineage);
                savedCount++;
            } catch (Exception e) {
                log.warn("保存血缘失败: {} → {}, error={}",
                        lineage.getSourceTable(), lineage.getTargetTable(), e.getMessage());
            }
        }

        result.setSuccess(true);
        result.setTotalStatements(statements.length);
        result.setTableLevelParsed(tableLevelCount);
        result.setColumnLevelParsed(columnLevelCount);
        result.setSavedCount(savedCount);
        result.setSummary(String.format(
                "解析完成：%d 条 SQL，%d 条表级血缘 + %d 条列级血缘，成功入库 %d 条",
                statements.length, tableLevelCount, columnLevelCount, savedCount));
        return result;
    }

    /**
     * 列级血缘解析：INSERT INTO t(c1,c2,...) SELECT x1,x2,... FROM s
     *
     * <p>按 SELECT 列顺序与目标列顺序一一对应建立映射。
     * 每个源表→目标表对生成一条记录，COLUMN_MAPPING 包含完整的列级映射 JSON。</p>
     */
    private List<WarehouseLineage> parseColumnLevelLineage(String sql, String taskName) {
        List<WarehouseLineage> results = new ArrayList<>();
        Matcher matcher = INSERT_COLUMN_PATTERN.matcher(sql);

        while (matcher.find()) {
            String targetTable = matcher.group(1).toUpperCase();
            String targetColsRaw = matcher.group(2);
            String selectColsRaw = matcher.group(3);
            String sourceTable = matcher.group(4).toUpperCase();

            // 解析目标列列表
            List<String> targetCols = parseColumnList(targetColsRaw);
            // 解析 SELECT 列列表（从 SELECT 到 FROM 之间的部分）
            List<String> sourceCols = parseSelectColumns(selectColsRaw);

            // 至少需要目标列和 SELECT 列都存在
            if (targetCols.isEmpty() || sourceCols.isEmpty()) {
                log.debug("列解析跳过：空列列表, target={}, sql片段={}",
                        targetTable, sql.substring(0, Math.min(100, sql.length())));
                continue;
            }

            // 按位置一一对应
            int minLen = Math.min(targetCols.size(), sourceCols.size());
            StringBuilder colMapJson = new StringBuilder("[");
            for (int i = 0; i < minLen; i++) {
                if (i > 0) colMapJson.append(",");
                colMapJson.append("{\"sourceCol\":\"")
                         .append(escapeJson(sourceCols.get(i)))
                         .append("\",\"targetCol\":\"")
                         .append(escapeJson(targetCols.get(i)))
                         .append("\"}");
            }
            colMapJson.append("]");

            WarehouseLineage lineage = buildBaseLineage(sourceTable, targetTable, taskName);
            lineage.setColumnMapping(colMapJson.toString());
            lineage.setRelationType("SQL_PARSE");
            lineage.setSource("AUTO_PARSE");
            lineage.setConfidence(0.90);
            results.add(lineage);

            log.debug("列级血缘: {} → {}, 列映射数={}", sourceTable, targetTable, minLen);
        }
        return results;
    }

    /**
     * 表级血缘解析（降级方案）：INSERT INTO t SELECT ... FROM s
     * 当列清单缺失时使用，不提取列映射
     */
    private WarehouseLineage parseTableLevelLineage(String sql, String taskName) {
        Matcher matcher = INSERT_TABLE_PATTERN.matcher(sql);
        if (matcher.find()) {
            String targetTable = matcher.group(1).toUpperCase();
            String sourceTable = matcher.group(2).toUpperCase();

            // 排除 INSERT INTO t SELECT * FROM t 自引用
            if (targetTable.equals(sourceTable)) {
                return null;
            }

            WarehouseLineage lineage = buildBaseLineage(sourceTable, targetTable, taskName);
            lineage.setRelationType("SQL_PARSE");
            lineage.setSource("AUTO_PARSE");
            lineage.setConfidence(0.85); // 表级解析置信度略低
            lineage.setRemark("表级解析（未提取列映射）");
            return lineage;
        }
        return null;
    }

    /**
     * 构建血缘基础对象（公共方法）
     */
    private WarehouseLineage buildBaseLineage(String sourceTable, String targetTable, String taskName) {
        WarehouseLineage lineage = new WarehouseLineage();
        lineage.setSourceTable(sourceTable);
        lineage.setTargetTable(targetTable);
        lineage.setTaskName(taskName);
        lineage.setIsValid(1);
        lineage.setIsVerified(0);

        // 自动填充分层层级信息
        enrichLayers(lineage);
        return lineage;
    }

    // ====== 影响分析 ======

    /**
     * 影响分析：查询目标表变更会影响哪些下游表
     *
     * <p>BFS 遍历血缘图，沿 SOURCE→TARGET 方向向下游扩展，
     * 返回完整的下游影响链（去重、防循环）。</p>
     *
     * @param tableName 要评估变更影响的表名
     * @param maxDepth  最大递归深度（默认5层）
     * @return 影响分析结果
     */
    public ImpactAnalysisResult analyzeImpact(String tableName, int maxDepth) {
        log.info("影响分析, tableName={}, maxDepth={}", tableName, maxDepth);

        ImpactAnalysisResult result = new ImpactAnalysisResult();
        result.setSourceTable(tableName.toUpperCase());

        List<ImpactNode> affectedNodes = new ArrayList<>();
        java.util.Set<String> visited = new java.util.HashSet<>();
        bfsImpact(tableName.toUpperCase(), 0, maxDepth, visited, affectedNodes);

        result.setAffectedTables(affectedNodes);
        result.setImpactDepth(affectedNodes.stream()
                .mapToInt(ImpactNode::getDepth)
                .max().orElse(0));
        result.setAffectedCount(affectedNodes.size());
        result.setSummary(String.format(
                "表 [%s] 变更将影响 %d 张下游表，最大影响深度 %d 层",
                tableName.toUpperCase(), affectedNodes.size(), result.getImpactDepth()));
        return result;
    }

    /**
     * BFS 下游影响遍历
     */
    private void bfsImpact(String tableName, int currentDepth, int maxDepth,
                           java.util.Set<String> visited, List<ImpactNode> result) {
        if (currentDepth >= maxDepth || visited.contains(tableName)) {
            return;
        }
        visited.add(tableName);

        List<WarehouseLineage> downstream = warehouseLineageDao.findBySourceTable(tableName);
        for (WarehouseLineage l : downstream) {
            if (!visited.contains(l.getTargetTable())) {
                ImpactNode node = new ImpactNode();
                node.setTableName(l.getTargetTable());
                node.setLayer(l.getTargetLayer());
                node.setDepth(currentDepth + 1);
                node.setRelationType(l.getRelationType());
                node.setSource(l.getSource());
                result.add(node);
                bfsImpact(l.getTargetTable(), currentDepth + 1, maxDepth, visited, result);
            }
        }
    }

    /**
     * 溯源分析：查询表数据来源链路
     *
     * @param tableName 目标表名
     * @param maxDepth  最大追溯深度
     * @return 上游溯源节点列表
     */
    public List<ImpactNode> traceSource(String tableName, int maxDepth) {
        log.info("溯源分析, tableName={}, maxDepth={}", tableName, maxDepth);

        List<ImpactNode> nodes = new ArrayList<>();
        java.util.Set<String> visited = new java.util.HashSet<>();
        bfsTrace(tableName.toUpperCase(), 0, maxDepth, visited, nodes);
        return nodes;
    }

    /**
     * BFS 上游溯源遍历
     */
    private void bfsTrace(String tableName, int currentDepth, int maxDepth,
                          java.util.Set<String> visited, List<ImpactNode> result) {
        if (currentDepth >= maxDepth || visited.contains(tableName)) {
            return;
        }
        visited.add(tableName);

        List<WarehouseLineage> upstream = warehouseLineageDao.findByTargetTable(tableName);
        for (WarehouseLineage l : upstream) {
            if (!visited.contains(l.getSourceTable())) {
                ImpactNode node = new ImpactNode();
                node.setTableName(l.getSourceTable());
                node.setLayer(l.getSourceLayer());
                node.setDepth(currentDepth + 1);
                node.setRelationType(l.getRelationType());
                node.setSource(l.getSource());
                result.add(node);
                bfsTrace(l.getSourceTable(), currentDepth + 1, maxDepth, visited, result);
            }
        }
    }

    // ====== 内部工具方法 ======

    /**
     * 解析目标列列表（逗号分隔，去除空格）
     */
    private List<String> parseColumnList(String raw) {
        List<String> cols = new ArrayList<>();
        for (String col : raw.split(",")) {
            col = col.trim().replaceAll("\\s+", " ");
            if (!col.isEmpty() && !col.equalsIgnoreCase("NULL")) {
                cols.add(col.toUpperCase());
            }
        }
        return cols;
    }

    /**
     * 解析 SELECT 列列表
     * 处理别名、函数调用、常量，提取最内层列引用
     */
    private List<String> parseSelectColumns(String raw) {
        List<String> cols = new ArrayList<>();

        // 逐列拆分（按逗号，但要处理括号嵌套）
        String[] parts = splitByCommaOutsideParens(raw);
        for (String part : parts) {
            part = part.trim();
            if (part.isEmpty()) continue;

            // 如果有 AS alias，取 AS 前的部分
            String withoutAlias = part.replaceAll("(?i)\\s+AS\\s+\\w+$", "").trim();

            // 如果是简单列引用（不含空格和括号），直接取
            if (!withoutAlias.contains(" ") && !withoutAlias.contains("(")) {
                cols.add(withoutAlias.replaceAll("[\"'`]", "").toUpperCase());
                continue;
            }

            // 函数调用：尝试提取函数参数中的列名
            // 如 COALESCE(col, 'default') → col
            // 如 CAST(col AS VARCHAR2(50)) → col
            String extracted = extractInnerColumn(withoutAlias);
            if (extracted != null && !extracted.isEmpty()) {
                cols.add(extracted);
            } else {
                cols.add("*"); // 无法解析，标记为通配
            }
        }
        return cols;
    }

    /**
     * 从函数/表达式内部提取列引用
     */
    private String extractInnerColumn(String expr) {
        // 常见模式：FUNC(col) 或 FUNC(col, ...)
        Matcher m = Pattern.compile(
                "(?:NVL|COALESCE|CAST|TRUNC|TO_CHAR|TO_DATE|TO_NUMBER|UPPER|LOWER|SUBSTR|TRIM|MAX|MIN|SUM|COUNT|AVG)\\s*\\(\\s*(\\w+)",
                Pattern.CASE_INSENSITIVE
        ).matcher(expr);
        if (m.find()) {
            return m.group(1).toUpperCase();
        }
        return null;
    }

    /**
     * 按逗号拆分，忽略括号内的逗号
     */
    private String[] splitByCommaOutsideParens(String raw) {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        StringBuilder current = new StringBuilder();
        for (char c : raw.toCharArray()) {
            if (c == '(') {
                depth++;
                current.append(c);
            } else if (c == ')') {
                depth--;
                current.append(c);
            } else if (c == ',' && depth == 0) {
                parts.add(current.toString());
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        if (current.length() > 0) {
            parts.add(current.toString());
        }
        return parts.toArray(new String[0]);
    }

    /**
     * JSON 字符串转义
     */
    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    /**
     * 自动填充源表和目标表的 layerType
     */
    private void enrichLayers(WarehouseLineage lineage) {
        try {
            TableBusinessMeta sourceMeta = tableBusinessMetaDao.findByTableName(lineage.getSourceTable());
            if (sourceMeta != null) {
                lineage.setSourceLayer(sourceMeta.getLayerType());
                lineage.setSourceTableId(sourceMeta.getId());
            }
            TableBusinessMeta targetMeta = tableBusinessMetaDao.findByTableName(lineage.getTargetTable());
            if (targetMeta != null) {
                lineage.setTargetLayer(targetMeta.getLayerType());
                lineage.setTargetTableId(targetMeta.getId());
            }
        } catch (Exception e) {
            log.warn("填充分层信息失败: {} → {}", lineage.getSourceTable(), lineage.getTargetTable());
        }
    }

    // ====== 返回结果 DTO ======

    /**
     * SQL 解析结果
     */
    public static class ParseResult {
        private boolean success;
        private int totalStatements;
        private int tableLevelParsed;
        private int columnLevelParsed;
        private int savedCount;
        private String summary;

        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }

        public int getTotalStatements() { return totalStatements; }
        public void setTotalStatements(int totalStatements) { this.totalStatements = totalStatements; }

        public int getTableLevelParsed() { return tableLevelParsed; }
        public void setTableLevelParsed(int tableLevelParsed) { this.tableLevelParsed = tableLevelParsed; }

        public int getColumnLevelParsed() { return columnLevelParsed; }
        public void setColumnLevelParsed(int columnLevelParsed) { this.columnLevelParsed = columnLevelParsed; }

        public int getSavedCount() { return savedCount; }
        public void setSavedCount(int savedCount) { this.savedCount = savedCount; }

        public String getSummary() { return summary; }
        public void setSummary(String summary) { this.summary = summary; }
    }

    /**
     * 影响分析结果
     */
    public static class ImpactAnalysisResult {
        private String sourceTable;
        private int affectedCount;
        private int impactDepth;
        private List<ImpactNode> affectedTables;
        private String summary;

        public String getSourceTable() { return sourceTable; }
        public void setSourceTable(String sourceTable) { this.sourceTable = sourceTable; }

        public int getAffectedCount() { return affectedCount; }
        public void setAffectedCount(int affectedCount) { this.affectedCount = affectedCount; }

        public int getImpactDepth() { return impactDepth; }
        public void setImpactDepth(int impactDepth) { this.impactDepth = impactDepth; }

        public List<ImpactNode> getAffectedTables() { return affectedTables; }
        public void setAffectedTables(List<ImpactNode> affectedTables) { this.affectedTables = affectedTables; }

        public String getSummary() { return summary; }
        public void setSummary(String summary) { this.summary = summary; }
    }

    /**
     * 影响节点（单张被影响的表）
     */
    public static class ImpactNode {
        private String tableName;
        private String layer;
        private int depth;
        private String relationType;
        private String source;

        public String getTableName() { return tableName; }
        public void setTableName(String tableName) { this.tableName = tableName; }

        public String getLayer() { return layer; }
        public void setLayer(String layer) { this.layer = layer; }

        public int getDepth() { return depth; }
        public void setDepth(int depth) { this.depth = depth; }

        public String getRelationType() { return relationType; }
        public void setRelationType(String relationType) { this.relationType = relationType; }

        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }
    }
}
