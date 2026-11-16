package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.dao.BusinessMetaDao;
import avicit.form.datagovernance.dao.QualityCheckDao;
import avicit.form.datagovernance.dao.RelationConfigDao;
import avicit.form.datagovernance.entity.AllColumnsInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@Service
@DS("lcqd")
public class SchemaBrowserService implements ISchemaBrowserService {

    private static final Logger log = LoggerFactory.getLogger(SchemaBrowserService.class);

    @Autowired
    private QualityCheckDao qualityCheckDao;

    @Autowired
    private RelationConfigDao relationConfigDao;

    @Autowired
    private BusinessMetaDao businessMetaDao;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${datagov.monitor-owner:LCQD}")
    private String monitorOwner;

    @Cacheable(value = "tableSpaces")
    public List<String> getTablespaceList() {
        return qualityCheckDao.getTablespaces();
    }

    /**
     * 获取平台纳入治理的 schema/Owner 集合。
     */
    @Override
    public List<String> getGovernedOwners() {
        return qualityCheckDao.getGovernedOwners();
    }

    @Cacheable(value = "tablesList", key = "#tablespace")
    public List<String> getTablesListByTablespace(String tablespace) {
        return qualityCheckDao.getTablesByTablespace(tablespace);
    }

    /**
     * 获取治理范围内的「表名 + 表空间」清单（数据流向地图的表白名单来源）。
     *
     * <p>【2026-10-03 性能优化】原 SQL 还额外返回 pkColumn / fkCount，代价是对
     * ALL_CONS_COLUMNS ⋈ ALL_CONSTRAINTS 做两个 GROUP BY 聚合——该聚合在 Oracle 字典视图上
     * 固定约 2.7s 且与数据量无关（本机真机实测：原 3033ms；给子查询加 OWNER 白名单过滤后
     * 3123ms 无改善；删除后 343ms）。经全端穷尽核实，这两个字段无任何消费方，已从 SQL 移除。
     * 如需 PK/FK，请改走 /api/form/schema/table/{tableName} 或 /api/form/schema/columns-batch。</p>
     *
     * <p><b>本方法刻意不加 @Cacheable</b>：工程内仅 checkRules 有 @CacheEvict，
     * tableSpaces / tablesList 均无缓存清除点；若在此加缓存，元数据导入或纳管边界变更后
     * 会永久脏读，导致新导入的表在数据流向地图上静默消失。SQL 瘦身后单次耗时已降至 ~0.34s，
     * 缓存非必需。</p>
     */
    public List<Map<String, Object>> getAllTablesWithTablespace() {
        // 一次 SQL 取 表名 + 表空间（PK/FK 聚合已于 2026-10-03 移除，见上方说明）
        return EntityConvertUtil.toMapList(qualityCheckDao.getAllTablesWithPKAndFK(null));
    }

    /**
     * 获取字段详情。
     *
     * @param tableName String
     * @param tablespace String
     *
     * @return List<Map<String, Object>> 结果列表
     */
    public List<Map<String, Object>> getColumnDetails(String tableName, String tablespace) {
        log.info("getColumnDetails: tableName={}, tablespace={}", tableName, tablespace);

        List<Map<String, Object>> columns = EntityConvertUtil.toMapList(qualityCheckDao.getTableColumnsDetail(tableName, tablespace));
        if (columns == null || columns.isEmpty()) {
            return columns;
        }

        try {
            // 并行执行 3 个独立的 DB 查询：PK、FK、关系配置
            CompletableFuture<List<Map<String, Object>>> pkFuture = CompletableFuture.supplyAsync(() -> {
                List<Map<String, Object>> pks = EntityConvertUtil.toMapList(qualityCheckDao.getPKConstraints(tableName, tablespace));
                log.debug("getPKConstraints 查询到 {} 条主键", pks.size());
                return pks;
            });
            CompletableFuture<List<Map<String, Object>>> fkFuture = CompletableFuture.supplyAsync(() -> {
                List<Map<String, Object>> fks = EntityConvertUtil.toMapList(qualityCheckDao.getFKConstraintsByTable(tableName, tablespace));
                log.debug("getFKConstraintsByTable 查询到 {} 条外键约束", fks.size());
                return fks;
            });
            CompletableFuture<List<Map<String, Object>>> relFuture = CompletableFuture.supplyAsync(() -> {
                List<Map<String, Object>> rels = EntityConvertUtil.toMapList(relationConfigDao.selectByChildTable(tableName));
                log.debug("selectByChildTable 查询到 {} 条关系配置", rels.size());
                return rels;
            });

            CompletableFuture.allOf(pkFuture, fkFuture, relFuture).join();

            Set<String> pkColumns = extractPkColumns(pkFuture.get());
            Map<String, List<Map<String, Object>>> mergedFKMap = buildMergedFKMap(fkFuture.get(), relFuture.get());
            log.info("并行查询完成: PK={}, FK={}, 关系配置={}", pkColumns.size(), fkFuture.get().size(), relFuture.get().size());

            annotateColumnsWithFK(columns, pkColumns, mergedFKMap);
        } catch (Exception e) {
            log.warn("查询表 [{}] 的主外键约束信息失败，仅返回基本字段详情: {}", tableName, e.getMessage());
            for (Map<String, Object> col : columns) {
                col.put("isPK", false);
                col.put("fkRelations", new ArrayList<>());
            }
        }

        return columns;
    }

    /** 从 PK 约束列表提取主键列名集合。 */
    private Set<String> extractPkColumns(List<Map<String, Object>> pkList) {
        Set<String> pkColumns = new HashSet<>();
        for (Map<String, Object> pk : pkList) {
            pkColumns.add(String.valueOf(pk.get("columnName")).toUpperCase());
        }
        return pkColumns;
    }

    /** 合并 DB 外键约束和手动关系配置，构建去重的外键关系映射。 */
    private Map<String, List<Map<String, Object>>> buildMergedFKMap(
            List<Map<String, Object>> dbFKList, List<Map<String, Object>> manualRelations) {
        Map<String, List<Map<String, Object>>> dbFKMap = buildDbFKMap(dbFKList);
        Map<String, List<Map<String, Object>>> manualFKMap = buildManualFKMap(manualRelations);
        return mergeFKMaps(dbFKMap, manualFKMap);
    }

    /** 构建 DB 外键约束映射（按子表列名分组）。 */
    private Map<String, List<Map<String, Object>>> buildDbFKMap(List<Map<String, Object>> dbFKList) {
        Map<String, List<Map<String, Object>>> map = new HashMap<>();
        for (Map<String, Object> fk : dbFKList) {
            String childColumn = String.valueOf(fk.get("childColumn")).toUpperCase();
            Map<String, Object> rel = new HashMap<>();
            rel.put("id", "DB_" + fk.get("constraintName"));
            rel.put("parentTable", fk.get("parentTable"));
            rel.put("parentColumn", fk.get("parentColumn"));
            rel.put("parentTablespace", fk.get("tablespace"));
            rel.put("status", "APPROVED");
            rel.put("source", "FK_CONSTRAINT");
            map.computeIfAbsent(childColumn, k -> new ArrayList<>()).add(rel);
        }
        return map;
    }

    /** 构建手动关系配置映射（按子表列名分组）。 */
    private Map<String, List<Map<String, Object>>> buildManualFKMap(List<Map<String, Object>> relations) {
        Map<String, List<Map<String, Object>>> map = new HashMap<>();
        for (Map<String, Object> rel : relations) {
            String childColumn = String.valueOf(rel.get("childColumn")).toUpperCase();
            Map<String, Object> relCopy = new HashMap<>();
            relCopy.put("id", rel.get("id"));
            relCopy.put("parentTable", rel.get("parentTable"));
            relCopy.put("parentColumn", rel.get("parentColumn"));
            relCopy.put("parentTablespace", rel.get("parentTablespace"));
            relCopy.put("status", rel.getOrDefault("status", "APPROVED"));
            relCopy.put("source", rel.get("source"));
            map.computeIfAbsent(childColumn, k -> new ArrayList<>()).add(relCopy);
        }
        return map;
    }

    /** 合并 DB 外键和手动外键映射，按 parentTable.parentColumn 去重。 */
    private Map<String, List<Map<String, Object>>> mergeFKMaps(
            Map<String, List<Map<String, Object>>> dbFKMap,
            Map<String, List<Map<String, Object>>> manualFKMap) {
        Map<String, List<Map<String, Object>>> merged = new HashMap<>();
        for (Map.Entry<String, List<Map<String, Object>>> entry : dbFKMap.entrySet()) {
            merged.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        for (Map.Entry<String, List<Map<String, Object>>> entry : manualFKMap.entrySet()) {
            String col = entry.getKey();
            List<Map<String, Object>> mergedList = merged.getOrDefault(col, new ArrayList<>());
            Set<String> existingKeys = new HashSet<>();
            for (Map<String, Object> fk : mergedList) {
                existingKeys.add(buildFKKey(fk));
            }
            for (Map<String, Object> fk : entry.getValue()) {
                String key = buildFKKey(fk);
                if (!existingKeys.contains(key)) {
                    mergedList.add(fk);
                    existingKeys.add(key);
                }
            }
            merged.put(col, mergedList);
        }
        return merged;
    }

    /** 构建外键去重键：PARENT_TABLE.PARENT_COLUMN（大写）。 */
    private String buildFKKey(Map<String, Object> fk) {
        return String.valueOf(fk.get("parentTable")).toUpperCase() + "." +
               String.valueOf(fk.get("parentColumn")).toUpperCase();
    }

    /** 为每列标注 isPK 和 fkRelations 属性。 */
    private void annotateColumnsWithFK(List<Map<String, Object>> columns,
            Set<String> pkColumns, Map<String, List<Map<String, Object>>> mergedFKMap) {
        for (Map<String, Object> col : columns) {
            String columnName = String.valueOf(col.get("columnName")).toUpperCase();
            col.put("isPK", pkColumns.contains(columnName));
            col.put("fkRelations", mergedFKMap.getOrDefault(columnName, new ArrayList<>()));
        }
    }

    /**
     * 轻量查询指定表空间下的表名列表（关系配置模块专用）
     * 仅查 ALL_TABLES，不做 PK/FK 关联。
     * 入参转大写以匹配 Oracle 数据字典存储格式，避免 UPPER() 阻塞索引。
     */
    public List<Map<String, Object>> getTableNamesByTablespace(String tablespace) {
        return EntityConvertUtil.toMapList(qualityCheckDao.getTableNamesByTablespace(tablespace.toUpperCase()));
    }

    /**
     * 轻量查询指定表的字段名列表（关系配置模块专用）
     * 仅查 ALL_TAB_COLUMNS + ALL_COL_COMMENTS，不查约束表。
     * 入参转大写以匹配 Oracle 数据字典存储格式，避免 UPPER() 阻塞索引。
     */
    public List<Map<String, Object>> getColumnNamesByTable(String tableName, String tablespace) {
        return EntityConvertUtil.toMapList(qualityCheckDao.getColumnNamesByTable(tableName.toUpperCase(), tablespace.toUpperCase()));
    }

    /**
     * 按关键词搜索表（下拉远程搜索，限制50条）
     * @param keyword 搜索关键词
     * @return 匹配的表列表（含 tableName, tablespace），最多50条
     */
    public List<Map<String, Object>> searchTablesByKeyword(String keyword, String tablespace) {
        return EntityConvertUtil.toMapList(qualityCheckDao.searchTablesByKeyword(
                keyword.toUpperCase(),
                tablespace == null || tablespace.trim().isEmpty() ? null : tablespace.toUpperCase()));
    }

    // ========== Controller 兼容方法 ==========

    /**
     * 获取SchemaTree。
     *
     * @param keyword String
     *
     * @return List<Map<String, Object>> 结果列表
     */
    public List<Map<String, Object>> getSchemaTree(String keyword) {
        List<Map<String, Object>> trees = new ArrayList<>();
        // 已建模物理表名集合（大写），用于区分「经建模平台发布」与「未建模种子表」
        Set<String> modeledTables = loadModeledTableNames();
        List<String> tablespaces = getTablespaceList();

        // 【性能优化 2026-10】一次取全部 (表空间, 表名)，替代原先按表空间循环的 N 次字典查询（N+1 消除）。
        // 用 LinkedHashSet 去重：原 getTablesByTablespace 带 DISTINCT TABLE_NAME，同一表空间内同表名只出现一次；
        // SQL 以 ORDER BY TABLESPACE_NAME, TABLE_NAME 返回，逐行插入天然保持「同一表空间内表名升序」，
        // 与原先逐表空间 ORDER BY TABLE_NAME 的结果逐字节等价。
        Map<String, Set<String>> tablesByTablespace = new HashMap<>();
        List<Map<String, Object>> allRows = businessMetaDao.findAllTablesWithTablespace();
        if (allRows != null) {
            for (Map<String, Object> row : allRows) {
                Object tsObj = row.get("TABLESPACE_NAME");
                Object tnObj = row.get("TABLE_NAME");
                if (tsObj == null || tnObj == null) continue;
                tablesByTablespace
                        .computeIfAbsent(tsObj.toString(), k -> new LinkedHashSet<>())
                        .add(tnObj.toString());
            }
        }

        String kw = (keyword == null || keyword.isEmpty()) ? null : keyword.toUpperCase();
        for (String ts : tablespaces) {
            Map<String, Object> tsNode = new HashMap<>();
            tsNode.put("name", ts);
            tsNode.put("type", "tablespace");
            List<Map<String, Object>> children = new ArrayList<>();
            Set<String> tables = tablesByTablespace.getOrDefault(ts, java.util.Collections.emptySet());
            for (String t : tables) {
                if (kw == null || t.toUpperCase().contains(kw)) {
                    Map<String, Object> tableNode = new HashMap<>();
                    tableNode.put("name", t);
                    tableNode.put("type", "table");
                    tableNode.put("tablespace", ts);
                    tableNode.put("modeled", modeledTables.contains(t));
                    children.add(tableNode);
                }
            }
            tsNode.put("children", children);
            trees.add(tsNode);
        }
        return trees;
    }

    /**
     * 查询经数据建模平台（DG_DM_MODEL_TABLE）发布过的物理表名集合（大写）。
     *
     * <p>元数据工作台据此区分「已建模表」与「未建模种子表」：未建模表不按标签类
     * 治理数据处理，而是按真实业务场景（表结构/字段/主外键/注释）展示。</p>
     */
    private Set<String> loadModeledTableNames() {
        try {
            List<String> names = jdbcTemplate.queryForList(
                    "SELECT DISTINCT UPPER(TABLE_NAME) FROM DG_DM_MODEL_TABLE", String.class);
            return new HashSet<>(names);
        } catch (Exception e) {
            log.warn("查询已建模表名集合失败: {}", e.getMessage());
            return new HashSet<>();
        }
    }

    public List<Map<String, Object>> getColumnList(String tableName, String tablespace) {
        return getColumnDetails(tableName, tablespace);
    }

    /**
     * 获取IndexList。
     *
     * @param tableName String
     *
     * @return List<Map<String, Object>> 结果列表
     */
    public List<Map<String, Object>> getIndexList(String tableName) {
        try {
            String sql = "SELECT I.INDEX_NAME AS \"indexName\", " +
                    "I.INDEX_TYPE AS \"indexType\", " +
                    "I.UNIQUENESS AS \"uniqueness\", " +
                    "IC.COLUMN_NAME AS \"columnName\", " +
                    "IC.COLUMN_POSITION AS \"columnPosition\" " +
                    "FROM ALL_INDEXES I " +
                    "JOIN ALL_IND_COLUMNS IC ON I.INDEX_NAME = IC.INDEX_NAME AND I.TABLE_OWNER = IC.INDEX_OWNER " +
                    "WHERE I.TABLE_NAME = ? AND I.TABLE_OWNER = ? " +
                    "ORDER BY I.INDEX_NAME, IC.COLUMN_POSITION";
            return jdbcTemplate.queryForList(sql, tableName.toUpperCase(),
                    (monitorOwner != null ? monitorOwner : "LCQD").toUpperCase());
        } catch (Exception e) {
            log.warn("获取索引列表失败 table={}: {}", tableName, e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * 获取全量字段锚点（物理字段身份唯一事实来源）。
     *
     * <p>复用 {@link QualityCheckDao#getAllColumnsWithTableInfo} 一次查询 Oracle 数据字典
     * （ALL_TAB_COLUMNS + ALL_TABLES + ALL_COL_COMMENTS），组装成扁平锚点列表。
     * 锚点键约定：anchorKey = {@code tableName.columnName}（与前端 fieldAnchor.js 一致）。</p>
     */
    @Override
    public List<Map<String, Object>> getAllFieldAnchors() {
        List<AllColumnsInfo> columns = qualityCheckDao.getAllColumnsWithTableInfo(null);
        List<Map<String, Object>> anchors = new ArrayList<>();
        if (columns == null || columns.isEmpty()) {
            log.warn("getAllFieldAnchors: 未采集到物理字段元数据");
            return anchors;
        }

        for (AllColumnsInfo col : columns) {
            String tableName = col.getTableName();
            String columnName = col.getColumnName();
            if (tableName == null || tableName.isEmpty() || columnName == null || columnName.isEmpty()) {
                continue;
            }

            Map<String, Object> anchor = new HashMap<>();
            anchor.put("anchorKey", tableName + "." + columnName);
            anchor.put("tableName", tableName);
            anchor.put("tablespace", col.getTablespace() == null ? "" : col.getTablespace());
            anchor.put("columnName", columnName);
            anchor.put("dataType", col.getDataType());
            anchor.put("dataLength", col.getDataLength());
            anchor.put("comment", col.getComments() == null ? "" : col.getComments());
            anchors.add(anchor);
        }

        log.info("getAllFieldAnchors: 返回 {} 条字段锚点", anchors.size());
        return anchors;
    }

    /**
     * 批量获取全库字段并按表分组（替代前端 N+1 循环调用 getColumnDetails）。
     *
     * <p>3 次批量 SQL 完成全部标注（替代原 N 表 × 4 次查询）：
     * ① getAllColumnsWithTableInfo 全库字段；② getAllPKColumns 全库主键列；
     * ③ getFKConstraints 全库外键关系。每个字段标注 isPK / fkRelations，
     * 每张表附带 pkColumn（首个主键列）与 fkCount（外键关系数），
     * 与 getColumnDetails 单表接口的标注口径一致。</p>
     */
    @Override
    public List<Map<String, Object>> getAllColumnsGroupedByTable(String tablespace) {
        long start = System.currentTimeMillis();
        String ts = tablespace == null || tablespace.isEmpty() ? null : tablespace;
        List<AllColumnsInfo> rows = qualityCheckDao.getAllColumnsWithTableInfo(ts);
        List<Map<String, Object>> result = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            log.warn("getAllColumnsGroupedByTable: 未采集到物理字段元数据, tablespace={}", tablespace);
            return result;
        }

        // ★ 硬上限触顶告警（消除静默截断）：
        // QualityCheckMapper.xml#getAllColumnsWithTableInfo 尾部有 "WHERE ROWNUM <= 200000" 兜底，
        // 触顶时 Oracle 会静默丢弃尾部行，前端只表现为「部分表字段为空」，极易被误判为显示 bug。
        // 此处显式告警；该常量必须与 mapper 内的值保持一致。
        final int COLUMNS_HARD_LIMIT = 200000;
        if (rows.size() >= COLUMNS_HARD_LIMIT) {
            log.warn("getAllColumnsGroupedByTable: 列明细返回 {} 行，已触达硬上限 {}，"
                            + "结果可能被静默截断（tablespace={}）；请改为按表空间分片加载",
                    rows.size(), COLUMNS_HARD_LIMIT, tablespace);
        }

        // 批量主键列：key = TABLE.COLUMN（大写）
        Set<String> pkColumnKeys = new HashSet<>();
        Map<String, String> firstPkColumnByTable = new HashMap<>();
        for (Map<String, Object> pk : qualityCheckDao.getAllPKColumns(ts)) {
            String tableName = String.valueOf(pk.get("tableName"));
            String columnName = String.valueOf(pk.get("columnName")).toUpperCase();
            pkColumnKeys.add(tableName + "." + columnName);
            firstPkColumnByTable.putIfAbsent(tableName, columnName);
        }

        // 批量外键关系：按 子表.子列 分组，结构与 buildDbFKMap 的 rel 一致
        Map<String, List<Map<String, Object>>> fkByTableColumn = new HashMap<>();
        Map<String, Integer> fkCountByTable = new HashMap<>();
        List<Map<String, Object>> fkRows = EntityConvertUtil.toMapList(qualityCheckDao.getFKConstraints(ts));
        for (Map<String, Object> fk : fkRows) {
            String childTable = String.valueOf(fk.get("childTable"));
            Map<String, Object> rel = new HashMap<>();
            rel.put("id", "DB_" + fk.get("constraintName"));
            rel.put("parentTable", fk.get("parentTable"));
            rel.put("parentColumn", fk.get("parentColumn"));
            rel.put("parentTablespace", fk.get("tablespace"));
            rel.put("status", "APPROVED");
            rel.put("source", "FK_CONSTRAINT");
            fkByTableColumn.computeIfAbsent(childTable + "." + String.valueOf(fk.get("childColumn")).toUpperCase(),
                    k -> new ArrayList<>()).add(rel);
            fkCountByTable.merge(childTable, 1, Integer::sum);
        }

        // 按tableName 分组，保持 SQL 返回顺序（TABLE_NAME, COLUMN_ID 有序）
        Map<String, Map<String, Object>> byTable = new java.util.LinkedHashMap<>();
        for (AllColumnsInfo col : rows) {
            String tableName = col.getTableName();
            if (tableName == null || tableName.isEmpty()) {
                continue;
            }
            Map<String, Object> tableEntry = byTable.get(tableName);
            if (tableEntry == null) {
                tableEntry = new HashMap<>();
                tableEntry.put("tableName", tableName);
                tableEntry.put("tablespace", col.getTablespace() == null ? "" : col.getTablespace());
                tableEntry.put("pkColumn", firstPkColumnByTable.getOrDefault(tableName, ""));
                tableEntry.put("fkCount", fkCountByTable.getOrDefault(tableName, 0));
                tableEntry.put("columns", new ArrayList<Map<String, Object>>());
                byTable.put(tableName, tableEntry);
                result.add(tableEntry);
            }

            String columnName = col.getColumnName() == null ? "" : col.getColumnName().toUpperCase();
            Map<String, Object> column = new HashMap<>();
            column.put("columnName", col.getColumnName());
            column.put("dataType", col.getDataType());
            column.put("dataLength", col.getDataLength());
            column.put("nullable", col.getNullable());
            column.put("comments", col.getComments() == null ? "" : col.getComments());
            column.put("isPK", pkColumnKeys.contains(tableName + "." + columnName));
            column.put("fkRelations", fkByTableColumn.getOrDefault(tableName + "." + columnName, new ArrayList<>()));
            ((List<Map<String, Object>>) tableEntry.get("columns")).add(column);
        }

        log.info("getAllColumnsGroupedByTable: tablespace={}, 表数={}, 字段总数={}, PK列={}, FK关系={}, 耗时={}ms",
                tablespace, result.size(), rows.size(), pkColumnKeys.size(), fkRows.size(),
                System.currentTimeMillis() - start);
        return result;
    }

    /**
     * 批量获取治理范围内每张表的轻量摘要（主键列/外键数/字段数/建模标记），不含逐列明细。
     *
     * <p>组合 4 次轻量 SQL（表名+表空间 / 主键列 / 外键关系 / 列数聚合）+ 已建模表集合，
     * 替代 getAllColumnsGroupedByTable 的全库字段明细预加载。首屏只拉摘要，
     * 字段详情选中表时按需走 getColumnDetails，避免万表规模下的 20 万列硬上限与长耗时。</p>
     *
     * @param tablespace 表空间，空/null 表示全部治理范围内表空间
     * @return 每项包含 tableName / tablespace / tableComment / pkColumn / fkCount / columnCount / modeled
     */
    @Override
    public List<Map<String, Object>> getTableSummaries(String tablespace) {
        long start = System.currentTimeMillis();
        String ts = tablespace == null || tablespace.isEmpty() ? null : tablespace;

        // ① 表名 + 表空间（与原 /schema/tree 同源 findAllTablesWithTablespace：
        //    只排除 DG_/RS_ 前缀、不应用质量排除规则，保证树表数与原树一致）。
        //    该查询返回列名为大写 TABLESPACE_NAME / TABLE_NAME，且不按表空间过滤，
        //    故在此按 tablespace 过滤并按 (表空间, 表名) 去重（与原树 LinkedHashSet 去重等价）。
        List<Map<String, Object>> tables = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();
        for (Map<String, Object> row : businessMetaDao.findAllTablesWithTablespace()) {
            Object tsObj = row.get("TABLESPACE_NAME");
            Object tnObj = row.get("TABLE_NAME");
            if (tsObj == null || tnObj == null) continue;
            String rowTs = tsObj.toString();
            if (ts != null && !ts.equalsIgnoreCase(rowTs)) continue;
            String rowTn = tnObj.toString();
            if (!seenKeys.add(rowTs.toUpperCase() + "::" + rowTn.toUpperCase())) continue;
            Map<String, Object> t = new HashMap<>();
            t.put("tableName", rowTn);
            t.put("tablespace", rowTs);
            tables.add(t);
        }

        // ①.5 表注释（ALL_TAB_COMMENTS）：作为表中文名的兜底来源，
        //     供「业务域管理 → 批量绑定表」展示中文名、并在新建元数据记录时回填 TABLE_ALIAS。
        //     单独一次轻量字典查询，失败不影响主摘要。
        Map<String, String> commentByTable = new HashMap<>();
        try {
            List<Map<String, Object>> commentRows = businessMetaDao.findAllTableComments();
            if (commentRows != null) {
                for (Map<String, Object> row : commentRows) {
                    Object cTs = row.get("TABLESPACE_NAME");
                    Object cTn = row.get("TABLE_NAME");
                    Object cCm = row.get("COMMENTS");
                    if (cTn == null || cCm == null) continue;
                    String key = (cTs == null ? "" : cTs.toString().toUpperCase())
                            + "::" + cTn.toString().toUpperCase();
                    commentByTable.put(key, cCm.toString().trim());
                }
            }
        } catch (Exception e) {
            log.warn("getTableSummaries: 查询表注释失败，表中文名将为空: {}", e.getMessage());
        }

        // 已建模物理表名集合（用于区分「已建模」与「未建模种子表」，树节点/画像折叠态依赖）
        Set<String> modeledTables = loadModeledTableNames();

        // ② 每表首个主键列
        Map<String, String> firstPkByTable = new HashMap<>();
        for (Map<String, Object> pk : qualityCheckDao.getAllPKColumns(ts)) {
            String tableName = String.valueOf(pk.get("tableName")).toUpperCase();
            String columnName = String.valueOf(pk.get("columnName")).toUpperCase();
            firstPkByTable.putIfAbsent(tableName, columnName);
        }

        // ③ 每表外键关系数（按子表聚合）——轻量：只查 ALL_CONSTRAINTS 单表 GROUP BY，
        //    替代 getFKConstraints 的 ALL_CONS_COLUMNS×2 + ALL_TABLES 四路 JOIN（内网实测 121s，首屏超时根因）
        Map<String, Integer> fkCountByTable = new HashMap<>();
        for (Map<String, Object> fk : qualityCheckDao.getFKCountByTable(ts)) {
            String childTable = String.valueOf(fk.get("tableName")).toUpperCase();
            Object cnt = fk.get("fkCount");
            fkCountByTable.put(childTable, cnt == null ? 0 : ((Number) cnt).intValue());
        }

        // ④ 每表字段数（轻量 COUNT 聚合，不返回逐列明细）
        Map<String, Integer> columnCountByTable = new HashMap<>();
        for (Map<String, Object> cc : qualityCheckDao.getColumnCountByTable(ts)) {
            String tableName = String.valueOf(cc.get("tableName")).toUpperCase();
            Object cnt = cc.get("columnCount");
            columnCountByTable.put(tableName, cnt == null ? 0 : ((Number) cnt).intValue());
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> t : tables) {
            String tableName = t.get("tableName") == null ? "" : String.valueOf(t.get("tableName"));
            String tableNameKey = tableName.toUpperCase();
            String tsValue = t.get("tablespace") == null ? "" : String.valueOf(t.get("tablespace"));
            Map<String, Object> item = new HashMap<>();
            item.put("tableName", tableName);
            item.put("tablespace", tsValue);
            item.put("tableComment", commentByTable.getOrDefault(
                    tsValue.toUpperCase() + "::" + tableNameKey, ""));
            item.put("pkColumn", firstPkByTable.getOrDefault(tableNameKey, ""));
            item.put("fkCount", fkCountByTable.getOrDefault(tableNameKey, 0));
            item.put("columnCount", columnCountByTable.getOrDefault(tableNameKey, 0));
            item.put("modeled", modeledTables.contains(tableNameKey));
            result.add(item);
        }

        log.info("getTableSummaries: tablespace={}, 表数={}, 耗时={}ms",
                tablespace, result.size(), System.currentTimeMillis() - start);
        return result;
    }
}