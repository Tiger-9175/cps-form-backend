package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.common.DataGovernanceConstants;
import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.SqlIdentifierValidator;
import avicit.form.datagovernance.common.StringUtils;
import avicit.form.datagovernance.dto.RelationBatchAddRequest;
import avicit.form.datagovernance.dto.TableRelationConfigCreateRequest;
import avicit.form.datagovernance.dto.TableRelationConfigUpdateRequest;
import avicit.form.datagovernance.dao.AuditLogDao;
import avicit.form.datagovernance.dao.OracleMetaDao;
import avicit.form.datagovernance.dao.QualityCheckDao;
import avicit.form.datagovernance.dao.RelationConfigDao;
import avicit.form.datagovernance.entity.RelationConfig;
import avicit.form.datagovernance.dao.SamplingLogDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 自动化关系发现服务
 *
 * <p>功能描述：</p>
 * <ul>
 *   <li>自动发现表之间的外键关系（基于字段名相似度、类型匹配等）</li>
 *   <li>支持单表空间、多表空间、跨表空间关系发现</li>
 *   <li>支持关系的人工审查、审批、拒绝、删除、恢复</li>
 *   <li>支持手动新增、编辑关系配置</li>
 *   <li>支持批量操作（批量新增、删除、恢复、审批、拒绝）</li>
 *   <li>支持从数据库外键约束导入已有关系</li>
 *   <li>支持数据抽样验证关系，更新置信度</li>
 * </ul>
 *
 * <p>核心算法：</p>
 * <ul>
 *   <li>字段名相似度匹配（如 DEPT_ID ↔ DEPARTMENT_ID）</li>
 *   <li>字段类型一致性检查</li>
 *   <li>数据采样验证（可选，判断值域重合度）</li>
 *   <li>已有约束分析（利用Oracle字典视图）</li>
 *   <li>命名规范推断（如 *_ID 结尾的字段多为外键）</li>
 * </ul>
 *
 * @author 系统生成
 * @since 2026-07-04
 */
@Service
@DS("lcqd")
public class RelationDiscoveryService {

    private static final Logger log = LoggerFactory.getLogger(RelationDiscoveryService.class);

    @Autowired
    private OracleMetaDao oracleMetaDao;

    @Autowired
    private RelationConfigDao relationConfigDao;

    @Autowired
    private AuditLogDao auditLogDao;

    @Autowired
    private SamplingLogDao samplingLogDao;

    @Autowired
    private QualityCheckDao qualityCheckDao;

    @Autowired
    @org.springframework.context.annotation.Lazy
    private RelationDiscoveryService self; // 自注入，解决内部调用 @Transactional 失效问题
    @Value("${datagov.monitor-owner:LCQD}")
    private String monitorOwner;

    @Value("${datagov.system-operator:SYSTEM}")
    private String systemOperator;

    /** 表→表空间 缓存（线程安全，只构建一次） */
    private volatile Map<String, String> tableToTablespaceCache = null;

    /** 字段名相似度权重 */
    private static final double WEIGHT_NAME_SIMILARITY = 0.35;
    /** 类型匹配权重 */
    private static final double WEIGHT_TYPE_MATCH = 0.25;
    /** 命名规范权重 */
    private static final double WEIGHT_NAMING_CONVENTION = 0.20;
    /** 约束提示权重 */
    private static final double WEIGHT_CONSTRAINT_HINT = 0.15;
    /** 数据采样权重（可选） */
    private static final double WEIGHT_DATA_SAMPLE = 0.05;

    /**
     * 自动发现关系主方法
     *
     * <p>扫描指定表空间内的所有表，两两对比字段，计算关联置信度，发现潜在外键关系。</p>
     * <p>高置信度关系自动入库，低置信度关系存入待审查表。</p>
     *
     * @param tablespace 限制扫描的表空间（null表示跨所有表空间）
     * @param confidenceThreshold 置信度阈值（0-1）
     * @return 发现结果，包含totalDiscovered、autoInserted、pendingReview、highConfidenceList、lowConfidenceList
     */
    public Map<String, Object> discoverRelations(String tablespace, double confidenceThreshold) {
        Map<String, Object> result = new HashMap<>();

        // 1. 获取所有表（支持跨表空间）
        List<String> allTables = getAllTablesForDiscovery(tablespace);

        // 2. 一次性预加载所有表的字段信息（消除 N+1 查询）
        Map<String, List<Map<String, Object>>> tableColumnsMap = batchLoadTableColumns(allTables);

        // 3. 获取已配置关系，构建排除集合（防止重复发现）
        Set<String> configuredRelationKeys = getExistingRelationKeys();

        List<Map<String, Object>> highConfidenceList = new ArrayList<>();
        List<Map<String, Object>> lowConfidenceList = new ArrayList<>();

        // 4. 两两遍历表，计算潜在关系（排除已配置关系）
        for (int i = 0; i < allTables.size(); i++) {
            for (int j = i + 1; j < allTables.size(); j++) {
                String tableA = allTables.get(i);
                String tableB = allTables.get(j);

                // 从预加载的 Map 中获取字段信息（O(1) 查找，无 SQL 查询）
                List<Map<String, Object>> columnsA = tableColumnsMap.getOrDefault(tableA, Collections.emptyList());
                List<Map<String, Object>> columnsB = tableColumnsMap.getOrDefault(tableB, Collections.emptyList());
                
                // 字段级对比，计算置信度
                for (Map<String, Object> colA : columnsA) {
                    for (Map<String, Object> colB : columnsB) {
                        double confidence = calculateConfidence(colA, colB, tableA, tableB);
                        
                        if (confidence > 0) {
                            // 排除已配置关系（不论状态，已配置过的都不应重复发现）
                            String forwardKey = tableA + "." + colA.get("columnName") + "→" + tableB + "." + colB.get("columnName");
                            String reverseKey = tableB + "." + colB.get("columnName") + "→" + tableA + "." + colA.get("columnName");
                            if (configuredRelationKeys.contains(forwardKey) || configuredRelationKeys.contains(reverseKey)) {
                                continue; // 跳过已配置关系
                            }
                            
                            Map<String, Object> relation = buildRelationMap(
                                    tableA, colA, tableB, colB, confidence);
                            
                            if (confidence >= confidenceThreshold) {
                                highConfidenceList.add(relation);
                            } else {
                                lowConfidenceList.add(relation);
                            }
                        }
                    }
                }
            }
        }
        
        // 高置信度自动入库（source=AUTO, status=APPROVED）- 批量插入
        int autoInsertedCount = 0;
        if (!highConfidenceList.isEmpty()) {
            for (Map<String, Object> rel : highConfidenceList) {
                rel.put("source", DataGovernanceConstants.SOURCE_AUTO);
                rel.put("status", DataGovernanceConstants.RELATION_STATUS_APPROVED);
                rel.put("relationType", "");
                rel.put("description", "");
            }
            try {
                relationConfigDao.batchInsert(toEntityList(highConfidenceList));
                autoInsertedCount = highConfidenceList.size();
            } catch (Exception e) {
                log.error("批量插入高置信度关系失败", e);
            }
        }
        
        // 低置信度存入待审查表
        saveToPendingReview(lowConfidenceList);
        
        result.put("totalDiscovered", highConfidenceList.size() + lowConfidenceList.size());
        result.put("autoInserted", autoInsertedCount);
        result.put("pendingReview", lowConfidenceList.size());
        result.put("highConfidenceList", highConfidenceList);
        result.put("lowConfidenceList", lowConfidenceList);
        
        return result;
    }

    /**
     * 计算两个字段之间的关联置信度
     *
     * <p>评分维度：</p>
     * <ul>
     *   <li>字段名相似度（如 DEPT_ID ≈ DEPARTMENT_ID）</li>
     *   <li>数据类型匹配度（完全一致1.0，兼容0.7，不兼容0.0）</li>
     *   <li>命名规范加分（*_ID 结尾）</li>
     *   <li>表名_ID 模式匹配加分</li>
     * </ul>
     *
     * @param colA 字段A信息
     * @param colB 字段B信息
     * @param tableA 表A名称
     * @param tableB 表B名称
     * @return 置信度（0-1）
     */
    private double calculateConfidence(Map<String, Object> colA, Map<String, Object> colB,
                                       String tableA, String tableB) {
        String colNameA = ((String) colA.get("columnName")).toUpperCase();
        String colNameB = ((String) colB.get("columnName")).toUpperCase();
        String typeA = (String) colA.get("dataType");
        String typeB = (String) colB.get("dataType");
        
        // 1. 字段名相似度
        double nameSimilarity = StringUtils.calculateNameSimilarity(colNameA, colNameB);
        
        // 2. 类型匹配度
        double typeMatchScore = calculateTypeMatchScore(typeA, typeB);
        
        // 基础置信度 = 名字相似度 × 0.6 + 类型匹配度 × 0.4
        double confidence = nameSimilarity * 0.6 + typeMatchScore * 0.4;
        
        // 额外加分：符合命名规范（*_ID 结尾）
        if (colNameA.endsWith(DataGovernanceConstants.ID_SUFFIX) || colNameB.endsWith(DataGovernanceConstants.ID_SUFFIX)) {
            confidence = Math.min(confidence + 0.1, 1.0);
        }
        
        // 额外加分：表名_ID 模式匹配（如 USER.USER_ID ↔ ORDER.USER_ID）
        boolean idPatternA = colNameA != null && colNameA.equals(tableB + DataGovernanceConstants.ID_SUFFIX);
        boolean idPatternB = colNameB != null && colNameB.equals(tableA + DataGovernanceConstants.ID_SUFFIX);
        if (idPatternA || idPatternB) {
            confidence = Math.min(confidence + 0.1, 1.0);
        }
        
        return confidence;
    }

    /**
     * 计算类型匹配度
     *
     * <p>匹配规则：</p>
     * <ul>
     *   <li>完全一致 → 1.0</li>
     *   <li>类型兼容（同大类） → 0.7</li>
     *   <li>完全不兼容 → 0.0</li>
     * </ul>
     *
     * @param typeA 类型A
     * @param typeB 类型B
     * @return 类型匹配度（0-1）
     */
    private double calculateTypeMatchScore(String typeA, String typeB) {
        if (typeA == null || typeB == null) {
            return 0.0;
        }
        // 去除括号中的长度/精度，只比较基础类型
        String baseTypeA = typeA.replaceAll("\\(.*\\)", "").trim().toUpperCase();
        String baseTypeB = typeB.replaceAll("\\(.*\\)", "").trim().toUpperCase();
        
        // 完全相同
        if (baseTypeA.equals(baseTypeB)) {
            return 1.0;
        }
        
        // 数字类型互相兼容
        boolean isNumberA = DataGovernanceConstants.NUMBER_TYPE.equals(baseTypeA) ||
                           DataGovernanceConstants.INTEGER_TYPE.equals(baseTypeA) ||
                           DataGovernanceConstants.INT_TYPE.equals(baseTypeA) ||
                           DataGovernanceConstants.DECIMAL_TYPE.equals(baseTypeA) ||
                           DataGovernanceConstants.NUMERIC_TYPE.equals(baseTypeA) ||
                           DataGovernanceConstants.FLOAT_TYPE.equals(baseTypeA) ||
                           DataGovernanceConstants.DOUBLE_TYPE.equals(baseTypeA) ||
                           DataGovernanceConstants.REAL_TYPE.equals(baseTypeA);
        boolean isNumberB = DataGovernanceConstants.NUMBER_TYPE.equals(baseTypeB) ||
                           DataGovernanceConstants.INTEGER_TYPE.equals(baseTypeB) ||
                           DataGovernanceConstants.INT_TYPE.equals(baseTypeB) ||
                           DataGovernanceConstants.DECIMAL_TYPE.equals(baseTypeB) ||
                           DataGovernanceConstants.NUMERIC_TYPE.equals(baseTypeB) ||
                           DataGovernanceConstants.FLOAT_TYPE.equals(baseTypeB) ||
                           DataGovernanceConstants.DOUBLE_TYPE.equals(baseTypeB) ||
                           DataGovernanceConstants.REAL_TYPE.equals(baseTypeB);
        if (isNumberA && isNumberB) {
            return 0.7;
        }

        // 字符类型互相兼容
        boolean isCharA = baseTypeA.startsWith(DataGovernanceConstants.VARCHAR_TYPE) ||
                         DataGovernanceConstants.CHAR_TYPE.equals(baseTypeA) ||
                         DataGovernanceConstants.VARCHAR2_TYPE.equals(baseTypeA) ||
                         DataGovernanceConstants.NVARCHAR2_TYPE.equals(baseTypeA) ||
                         DataGovernanceConstants.NCHAR_TYPE.equals(baseTypeA) ||
                         DataGovernanceConstants.CLOB_TYPE.equals(baseTypeA) ||
                         DataGovernanceConstants.NCLOB_TYPE.equals(baseTypeA);
        boolean isCharB = baseTypeB.startsWith(DataGovernanceConstants.VARCHAR_TYPE) ||
                         DataGovernanceConstants.CHAR_TYPE.equals(baseTypeB) ||
                         DataGovernanceConstants.VARCHAR2_TYPE.equals(baseTypeB) ||
                         DataGovernanceConstants.NVARCHAR2_TYPE.equals(baseTypeB) ||
                         DataGovernanceConstants.NCHAR_TYPE.equals(baseTypeB) ||
                         DataGovernanceConstants.CLOB_TYPE.equals(baseTypeB) ||
                         DataGovernanceConstants.NCLOB_TYPE.equals(baseTypeB);
        if (isCharA && isCharB) {
            return 0.7;
        }

        // 日期类型互相兼容
        boolean isDateA = DataGovernanceConstants.DATE_TYPE.equals(baseTypeA) ||
                         DataGovernanceConstants.TIMESTAMP_TYPE.equals(baseTypeA) ||
                         baseTypeA.startsWith(DataGovernanceConstants.TIMESTAMP_TYPE);
        boolean isDateB = DataGovernanceConstants.DATE_TYPE.equals(baseTypeB) ||
                         DataGovernanceConstants.TIMESTAMP_TYPE.equals(baseTypeB) ||
                         baseTypeB.startsWith(DataGovernanceConstants.TIMESTAMP_TYPE);
        if (isDateA && isDateB) {
            return 0.7;
        }
        
        return 0.0;
    }

    /**
     * 获取所有待发现的表（支持跨表空间）
     *
     * <p>使用单条 SQL 查询所有表及其表空间，避免多次循环查询。</p>
     *
     * @param tablespace 表空间名称（null表示所有表空间）
     * @return 表名列表
     */
    private List<String> getAllTablesForDiscovery(String tablespace) {
        List<Map<String, Object>> allTablesWithSpace = EntityConvertUtil.toMapList(qualityCheckDao.getAllTablesWithTablespace(tablespace));

        return allTablesWithSpace.stream()
                .map(row -> String.valueOf(row.get("tableName")))
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * 构建 table→tablespace 的缓存（线程安全，双重检查锁）
     */
    private void buildTablespaceCacheIfNeeded() {
        if (tableToTablespaceCache != null) {
            return;
        }
        synchronized (this) {
            if (tableToTablespaceCache != null) {
                return;
            }
            Map<String, String> cache = new HashMap<>();
            // 统一使用 QualityCheckDao 查询元数据（表空间、表列表）
            List<Map<String, Object>> allTables = EntityConvertUtil.toMapList(qualityCheckDao.getAllTablesWithTablespace(null));
            for (Map<String, Object> table : allTables) {
                String tableName = String.valueOf(table.get("tableName"));
                String tablespace = String.valueOf(table.get("tablespace"));
                cache.put(tableName, tablespace);
            }
            tableToTablespaceCache = cache;
        }
    }

    /**
     * 根据表名获取其所属表空间（使用类级缓存，O(1) 查找）
     *
     * @param tableName 表名
     * @return 表空间名称
     */
    private String getTablespaceForTable(String tableName) {
        buildTablespaceCacheIfNeeded();
        String tablespace = tableToTablespaceCache.get(tableName);
        if (tablespace != null) {
            return tablespace;
        }
        return "USERS";
    }

    /**
     * 批量预加载表字段信息，避免双重循环内 N+1 查询
     *
     * <p>使用 getAllColumnsWithTableInfo 一次性查出所有字段，按表名分组。</p>
     *
     * @param allTables 需要加载字段的表名列表
     * @return Map&lt;tableName, List&lt;字段信息&gt;&gt;
     */
    private Map<String, List<Map<String, Object>>> batchLoadTableColumns(List<String> allTables) {
        Map<String, List<Map<String, Object>>> tableColumnsMap = new HashMap<>();
        // 一次性查出所有表的字段信息（单条 SQL）
        List<Map<String, Object>> allColumns = EntityConvertUtil.toMapList(qualityCheckDao.getAllColumnsWithTableInfo(null));
        for (Map<String, Object> col : allColumns) {
            String tableName = String.valueOf(col.get("tableName"));
            tableColumnsMap.computeIfAbsent(tableName, k -> new ArrayList<>()).add(col);
        }
        return tableColumnsMap;
    }

    /**
     * 构建关系Map
     *
     * @param childTable 子表名
     * @param childCol 子表字段
     * @param parentTable 父表名
     * @param parentCol 父表字段
     * @param confidence 置信度
     * @return 关系Map
     */
    private Map<String, Object> buildRelationMap(String childTable, Map<String, Object> childCol,
                                                  String parentTable, Map<String, Object> parentCol,
                                                  double confidence) {
        Map<String, Object> relation = new HashMap<>();
        relation.put("childTable", childTable);
        relation.put("childColumn", childCol.get("columnName"));
        relation.put("childType", childCol.get("dataType"));
        relation.put("childComment", childCol.get("comments"));
        relation.put("keyName", "FK_" + childTable + "_" + parentTable + "_AUTO");
        relation.put("parentTable", parentTable);
        relation.put("parentColumn", parentCol.get("columnName"));
        relation.put("confidence", confidence);
        relation.put("discoverTime", new Date());
        relation.put("source", DataGovernanceConstants.SOURCE_AUTO_DISCOVER);
        return relation;
    }

    /**
     * 将低置信度关系存入 relationList(status=PENDING) - 批量插入
     *
     * <p>审查数据改为从 relationList 动态过滤 status=PENDING，不再使用独立 pendingReview 表。</p>
     *
     * @param lowConfidenceList 低置信度关系列表
     */
    private void saveToPendingReview(List<Map<String, Object>> lowConfidenceList) {
        if (lowConfidenceList.isEmpty()) {
            return;
        }
        for (Map<String, Object> rel : lowConfidenceList) {
            rel.put("status", DataGovernanceConstants.RELATION_STATUS_PENDING);
            rel.put("source", DataGovernanceConstants.SOURCE_AUTO);
            rel.put("relationType", "");
            rel.put("description", "");
        }
        try {
            relationConfigDao.batchInsert(toEntityList(lowConfidenceList));
        } catch (Exception e) {
            log.error("批量插入低置信度关系失败", e);
        }
    }

    /**
     * 多表空间关系发现
     *
     * <p>仅扫描指定表空间中的表，发现同表空间和跨表空间的关系。</p>
     *
     * @param tablespaces 指定扫描的表空间列表
     * @param confidenceThreshold 置信度阈值
     * @return 发现结果，包含totalCount、autoStoredCount、pendingReviewCount、crossTablespaceCount、sameTablespaceCount、details
     */
    public Map<String, Object> discoverRelationsMultiTablespace(List<String> tablespaces, double confidenceThreshold) {
        if (tablespaces == null || tablespaces.isEmpty()) {
            return discoverRelations(null, confidenceThreshold);
        }

        // 仅获取指定表空间中的表
        List<String> allTables = new ArrayList<>();
        for (String ts : tablespaces) {
            allTables.addAll(qualityCheckDao.getTablesByTablespace(ts));
        }

        // 一次性预加载所有表的字段信息（消除 N+1 查询）
        Map<String, List<Map<String, Object>>> tableColumnsMap = batchLoadTableColumns(allTables);

        // 获取已配置关系，构建排除集合
        Set<String> configuredRelationKeys = getExistingRelationKeys();

        // 执行两两遍历发现
        List<Map<String, Object>> highConfidenceList = new ArrayList<>();
        List<Map<String, Object>> lowConfidenceList = new ArrayList<>();
        discoverTablePairs(allTables, tableColumnsMap, configuredRelationKeys, confidenceThreshold, false, highConfidenceList, lowConfidenceList);

        // 高置信度自动入库 + 低置信度存入待审查
        int autoInsertedCount = autoStoreHighConfidence(highConfidenceList);
        saveToPendingReview(lowConfidenceList);

        // 统计跨表空间和同表空间数量
        int crossCount = countCrossTablespace(highConfidenceList) + countCrossTablespace(lowConfidenceList);
        int sameCount = highConfidenceList.size() + lowConfidenceList.size() - crossCount;

        return buildDiscoveryResult(highConfidenceList, lowConfidenceList, autoInsertedCount, crossCount, sameCount);
    }

    /**
     * 仅跨表空间关系发现
     *
     * <p>仅发现不同表空间之间的表关系（排除同表空间关系）。</p>
     *
     * @param confidenceThreshold 置信度阈值
     * @return 发现结果（仅包含跨表空间关系）
     */
    public Map<String, Object> discoverCrossTablespaceRelations(double confidenceThreshold) {
        List<String> allTables = getAllTablesForDiscovery(null);
        Map<String, List<Map<String, Object>>> tableColumnsMap = batchLoadTableColumns(allTables);
        Set<String> configuredRelationKeys = getExistingRelationKeys();

        List<Map<String, Object>> highConfidenceList = new ArrayList<>();
        List<Map<String, Object>> lowConfidenceList = new ArrayList<>();
        discoverTablePairs(allTables, tableColumnsMap, configuredRelationKeys, confidenceThreshold, true, highConfidenceList, lowConfidenceList);

        int autoInsertedCount = autoStoreHighConfidence(highConfidenceList);
        saveToPendingReview(lowConfidenceList);

        int total = highConfidenceList.size() + lowConfidenceList.size();
        return buildDiscoveryResult(highConfidenceList, lowConfidenceList, autoInsertedCount, total, 0);
    }

    /**
     * 表两两遍历发现关系（核心 O(n²) 算法）。
     * @param crossTablespaceOnly true 时仅处理跨表空间组合
     */
    private void discoverTablePairs(List<String> allTables,
            Map<String, List<Map<String, Object>>> tableColumnsMap,
            Set<String> configuredRelationKeys, double confidenceThreshold,
            boolean crossTablespaceOnly,
            List<Map<String, Object>> highConfidenceList,
            List<Map<String, Object>> lowConfidenceList) {
        for (int i = 0; i < allTables.size(); i++) {
            for (int j = i + 1; j < allTables.size(); j++) {
                String tableA = allTables.get(i);
                String tableB = allTables.get(j);
                String tablespaceA = getTablespaceForTable(tableA);
                String tablespaceB = getTablespaceForTable(tableB);
                if (crossTablespaceOnly && tablespaceA.equals(tablespaceB)) {
                    continue;
                }
                evaluateColumnPairs(tableA, tableB, tablespaceA, tablespaceB,
                        tableColumnsMap, configuredRelationKeys, confidenceThreshold,
                        crossTablespaceOnly, highConfidenceList, lowConfidenceList);
            }
        }
    }

    /** 评估两表间所有字段对的置信度，将高/低置信度关系分别收集。 */
    private void evaluateColumnPairs(String tableA, String tableB, String tablespaceA, String tablespaceB,
            Map<String, List<Map<String, Object>>> tableColumnsMap,
            Set<String> configuredRelationKeys, double confidenceThreshold,
            boolean crossTablespaceOnly,
            List<Map<String, Object>> highConfidenceList,
            List<Map<String, Object>> lowConfidenceList) {
        List<Map<String, Object>> columnsA = tableColumnsMap.getOrDefault(tableA, Collections.emptyList());
        List<Map<String, Object>> columnsB = tableColumnsMap.getOrDefault(tableB, Collections.emptyList());
        for (Map<String, Object> colA : columnsA) {
            for (Map<String, Object> colB : columnsB) {
                double confidence = calculateConfidence(colA, colB, tableA, tableB);
                if (confidence <= 0) {
                    continue;
                }
                String forwardKey = tableA + "." + colA.get("columnName") + "→" + tableB + "." + colB.get("columnName");
                String reverseKey = tableB + "." + colB.get("columnName") + "→" + tableA + "." + colA.get("columnName");
                if (configuredRelationKeys.contains(forwardKey) || configuredRelationKeys.contains(reverseKey)) {
                    continue;
                }
                boolean isCross = !tablespaceA.equals(tablespaceB);
                Map<String, Object> relation = buildRelationMap(tableA, colA, tableB, colB, confidence);
                relation.put("childTablespace", tablespaceA);
                relation.put("parentTablespace", tablespaceB);
                relation.put("isCrossTablespace", crossTablespaceOnly ? true : isCross);
                if (confidence >= confidenceThreshold) {
                    highConfidenceList.add(relation);
                } else {
                    lowConfidenceList.add(relation);
                }
            }
        }
    }

    /** 高置信度关系自动入库（source=AUTO, status=APPROVED），返回入库数。 */
    private int autoStoreHighConfidence(List<Map<String, Object>> highConfidenceList) {
        if (highConfidenceList.isEmpty()) {
            return 0;
        }
        for (Map<String, Object> rel : highConfidenceList) {
            rel.put("status", DataGovernanceConstants.RELATION_STATUS_APPROVED);
            rel.put("source", DataGovernanceConstants.SOURCE_AUTO);
            rel.put("relationType", "");
            rel.put("description", "");
        }
        try {
            relationConfigDao.batchInsert(toEntityList(highConfidenceList));
            return highConfidenceList.size();
        } catch (Exception e) {
            log.error("批量插入高置信度关系失败", e);
            return 0;
        }
    }

    /** 统计跨表空间关系数量。 */
    private int countCrossTablespace(List<Map<String, Object>> relations) {
        return (int) relations.stream().filter(r -> Boolean.TRUE.equals(r.get("isCrossTablespace"))).count();
    }

    /** 构建发现结果 Map。 */
    private Map<String, Object> buildDiscoveryResult(
            List<Map<String, Object>> highConfidenceList,
            List<Map<String, Object>> lowConfidenceList,
            int autoInsertedCount, int crossCount, int sameCount) {
        Map<String, Object> result = new HashMap<>();
        result.put("totalCount", highConfidenceList.size() + lowConfidenceList.size());
        result.put("autoStoredCount", autoInsertedCount);
        result.put("pendingReviewCount", lowConfidenceList.size());
        result.put("crossTablespaceCount", crossCount);
        result.put("sameTablespaceCount", sameCount);
        result.put("details", mergeDetails(highConfidenceList, lowConfidenceList));
        return result;
    }

    /**
     * 合并高/低置信度列表为详情列表（前端展示用）
     *
     * @param highList 高置信度列表
     * @param lowList 低置信度列表
     * @return 合并后的列表
     */
    private List<Map<String, Object>> mergeDetails(List<Map<String, Object>> highList, List<Map<String, Object>> lowList) {
        List<Map<String, Object>> all = new ArrayList<>();
        all.addAll(highList);
        all.addAll(lowList);
        return all;
    }

    /**
     * 获取所有已配置关系的唯一键集合
     *
     * <p>用于在自动发现时排除已配置关系（不论状态：APPROVED/MANUAL/PENDING/REJECTED/DELETED）。</p>
     * <p>只要已经配置过（无论是否被否决或删除），都不应重复发现。</p>
     * <p>键格式：childTable.childColumn→parentTable.parentColumn</p>
     * <p>同时记录两个方向，因为自动发现可能以不同的子/主方向识别同一关系。</p>
     *
     * @return 已配置关系的唯一键集合
     */
    private Set<String> getExistingRelationKeys() {
        Set<String> keys = new HashSet<>();
        List<Map<String, Object>> existingRelations = EntityConvertUtil.toMapList(relationConfigDao.selectAll());
        for (Map<String, Object> rel : existingRelations) {
            String childTable = (String) rel.get("childTable");
            String childColumn = (String) rel.get("childColumn");
            String parentTable = (String) rel.get("parentTable");
            String parentColumn = (String) rel.get("parentColumn");
            // 记录两个方向，确保双向匹配
            keys.add(childTable + "." + childColumn + "→" + parentTable + "." + parentColumn);
            keys.add(parentTable + "." + parentColumn + "→" + childTable + "." + childColumn);
        }
        return keys;
    }

    /**
     * 获取所有待人工审查列表（V3.9.2 精简）
     *
     * <p>仅查询低置信度自动发现关系（STATUS=PENDING, CONFIDENCE<1.0）。</p>
     * <p>手动配置的关系（SOURCE=MANUAL, CONFIDENCE=1.0, STATUS=APPROVED）不在此列。</p>
     * <p>高置信度自动发现关系（STATUS=APPROVED）也不在此列。</p>
     * <p>设计约定：PENDING_REVIEW 是死状态，从未被任何代码赋值，V3.9.2 已彻底移除。</p>
     *
     * @return 待审查关系列表（仅低置信度自动发现）
     */
    public List<Map<String, Object>> getPendingReviewList() {
        return EntityConvertUtil.toMapList(relationConfigDao.selectByStatus(DataGovernanceConstants.RELATION_STATUS_PENDING));
    }

    /**
     * 分页获取待审查关系列表（V2.0新增，SQL层分页 → V3.9.2 精简）
     *
     * <p>SQL 层增加 CONFIDENCE &lt; 1.0 过滤，确保手动配置的关系（置信度固定为 1.0）不会进入审查。</p>
     *
     * @param keyword 关键词过滤（可选）
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return Map 包含 data、total、pageNum、pageSize
     */
    public Map<String, Object> getPendingReviewPage(String keyword, int pageNum, int pageSize) {
        if (pageSize > 200) pageSize = 200;
        int offset = (pageNum - 1) * pageSize;

        List<Map<String, Object>> list = EntityConvertUtil.toMapList(relationConfigDao.selectPendingReviewPage(
                keyword, DataGovernanceConstants.RELATION_STATUS_PENDING, offset, pageSize));
        int total = relationConfigDao.countPendingReview(
                keyword, DataGovernanceConstants.RELATION_STATUS_PENDING);

        Map<String, Object> result = new HashMap<>();
        result.put("data", list);
        result.put("total", total);
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        return result;
    }

    /**
     * 人工确认审查结果
     *
     * <p>状态转换：</p>
     * <ul>
     *   <li>approve: PENDING → APPROVED</li>
     *   <li>reject: PENDING → REJECTED（拉黑，永不再发现）</li>
     * </ul>
     *
     * @param relationId 关系ID
     * @param action 操作类型（approve/reject）
     */
    @Transactional(rollbackFor = Exception.class)
    public void confirmReview(Long relationId, String action) {
        log.info("开始审查关系配置, relationId={}, action={}", relationId, action);
        String newStatus = DataGovernanceConstants.REVIEW_ACTION_APPROVE_UPPER.equalsIgnoreCase(action) ? DataGovernanceConstants.RELATION_STATUS_APPROVED : DataGovernanceConstants.RELATION_STATUS_REJECTED;
        relationConfigDao.updateStatus(relationId, newStatus);
        log.info("关系状态已更新为: {}", newStatus);
        
        // 记录审计日志
        Map<String, Object> auditParams = new HashMap<>();
        auditParams.put("relationId", relationId);
        auditParams.put("action", action);
        auditParams.put("description", "审查通过/拒绝");
        auditParams.put("operator", getCurrentUser());
        auditParams.put("operateTime", new Date());
        auditLogDao.insertAuditLog(auditParams);
        log.info("审计日志已记录");
    }

    /**
     * 软删除关系：设置 status=DELETED
     *
     * <p>DELETED 的关系不会再被自动发现，但可通过恢复操作还原。</p>
     *
     * @param relationId 关系ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void softDeleteRelation(Long relationId) {
        log.info("开始软删除关系配置, relationId={}", relationId);
        relationConfigDao.updateStatus(relationId, DataGovernanceConstants.RELATION_STATUS_DELETED);
        log.info("关系状态已更新为 DELETED");
        
        // 记录审计日志
        Map<String, Object> auditParams = new HashMap<>();
        auditParams.put("relationId", relationId);
        auditParams.put("action", DataGovernanceConstants.AUDIT_ACTION_DELETE);
        auditParams.put("description", "软删除关系配置");
        auditParams.put("operator", getCurrentUser());
        auditParams.put("operateTime", new Date());
        auditLogDao.insertAuditLog(auditParams);
        log.info("审计日志已记录");
    }

    /**
     * 恢复已删除/已拒绝的关系
     *
     * <p>状态转换：</p>
     * <ul>
     *   <li>DELETED → APPROVED（直接恢复为已通过）</li>
     *   <li>REJECTED → PENDING（重新进入审查流程）</li>
     * </ul>
     *
     * @param relationId 关系ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void restoreRelation(Long relationId) {
        log.info("开始恢复关系配置, relationId={}", relationId);
        Map<String, Object> existing = EntityConvertUtil.toMap(relationConfigDao.selectById(relationId));
        if (existing != null) {
            String currentStatus = (String) existing.get("status");
            if (DataGovernanceConstants.RELATION_STATUS_DELETED.equals(currentStatus)) {
                // 已删除 → 恢复为已通过
                relationConfigDao.updateStatus(relationId, DataGovernanceConstants.RELATION_STATUS_APPROVED);
                Map<String, Object> auditParams = new HashMap<>();
                auditParams.put("relationId", relationId);
                auditParams.put("action", DataGovernanceConstants.AUDIT_ACTION_RESTORE);
                auditParams.put("description", "恢复关系配置至已通过");
                auditParams.put("operator", getCurrentUser());
                auditParams.put("operateTime", new Date());
                auditLogDao.insertAuditLog(auditParams);
                log.info("关系从 DELETED 恢复为 APPROVED");
            } else if (DataGovernanceConstants.RELATION_STATUS_REJECTED.equals(currentStatus)) {
                // 已拒绝 → 重新进入审查
                relationConfigDao.updateStatus(relationId, DataGovernanceConstants.RELATION_STATUS_PENDING);
                Map<String, Object> auditParams = new HashMap<>();
                auditParams.put("relationId", relationId);
                auditParams.put("action", DataGovernanceConstants.AUDIT_ACTION_RESTORE_TO_PENDING);
                auditParams.put("description", "恢复关系配置至待审查");
                auditParams.put("operator", getCurrentUser());
                auditParams.put("operateTime", new Date());
                auditLogDao.insertAuditLog(auditParams);
                log.info("关系从 REJECTED 恢复为 PENDING");
            }
        } else {
            log.warn("未找到关系配置, relationId={}", relationId);
        }
    }

    /**
     * 人工新增关系配置
     *
     * <p>固定属性：confidence=1.00, source=MANUAL, status=APPROVED</p>
     * <p>校验字段组合不重复（排除 DELETED 状态的记录）</p>
     *
     * @param relationData 关系数据
     * @return true-新增成功，false-已存在重复记录
     */
    @Transactional(rollbackFor = Exception.class)
    /**
     * 手动新增关系配置（DTO 入参版，消除 Controller 的 DTO→Map 转换）
     *
     * <p>将 DTO 字段组装为 Map 后委托给 {@link #addManualRelation(Map)} 执行。</p>
     *
     * @param request 新增请求 DTO
     * @return true 表示新增成功；false 表示关系已存在或参数不合法
     */
    public boolean addManualRelation(TableRelationConfigCreateRequest request) {
        Map<String, Object> relationData = new HashMap<>();
        relationData.put("childTable", request.getChildTable());
        relationData.put("childColumn", request.getChildColumn());
        relationData.put("childTablespace", request.getChildTablespace());
        relationData.put("parentTable", request.getParentTable());
        relationData.put("parentColumn", request.getParentColumn());
        relationData.put("parentTablespace", request.getParentTablespace());
        relationData.put("relationType", request.getRelationType());
        relationData.put("description", request.getDescription());
        relationData.put("creator", request.getCreator());
        relationData.put("isCross", request.getIsCross());
        relationData.put("remark", request.getRemark());
        return addManualRelation(relationData);
    }

    public boolean addManualRelation(Map<String, Object> relationData) {
        log.info("开始手动添加关系配置");
        
        // 数据类型兼容性校验：子表字段和主表字段必须为相同数据类型
        // 例如 NUMBER↔NUMBER, VARCHAR2↔VARCHAR2, DATE↔DATE
        // 跨类型配对（如 NUMBER↔VARCHAR2）不允许建立外键关系
        // 表名和字段名统一转为大写，确保与 Oracle 系统视图返回的大小写一致
        String childTable = ((String) relationData.get("childTable")).toUpperCase();
        String childColumn = ((String) relationData.get("childColumn")).toUpperCase();
        String parentTable = ((String) relationData.get("parentTable")).toUpperCase();
        String parentColumn = ((String) relationData.get("parentColumn")).toUpperCase();
        String childTablespace = (String) relationData.get("childTablespace");
        String parentTablespace = (String) relationData.get("parentTablespace");
        relationData.put("childTable", childTable);
        relationData.put("childColumn", childColumn);
        relationData.put("parentTable", parentTable);
        relationData.put("parentColumn", parentColumn);
        
        String childDataType = oracleMetaDao.selectDataType(monitorOwner, childTable, childColumn);
        String parentDataType = oracleMetaDao.selectDataType(monitorOwner, parentTable, parentColumn);
        if (childDataType != null && parentDataType != null && !childDataType.equals(parentDataType)) {
            log.warn("子表字段类型({})与主表字段类型({})不兼容，无法建立外键关系", childDataType, parentDataType);
            throw new DataGovernanceException("子表字段类型(" + childDataType + ")与主表字段类型(" + parentDataType + ")不兼容，无法建立外键关系");
        }

        // 校验字段组合是否已存在（排除 DELETED 状态）
        // 使用 selectByChildParent() 而非全表扫描 selectAll()
        // 注意：selectByChildParent 返回 List（可能含多状态历史记录），需遍历取首个非 DELETED 记录，
        // 不可直接 EntityConvertUtil.toMap(list)，否则反序列化 START_ARRAY 抛 500
        List<RelationConfig> matchedRows = relationConfigDao.selectByChildParent(childTable, childColumn, parentTable, parentColumn);
        RelationConfig matchedRow = null;
        if (matchedRows != null) {
            for (RelationConfig row : matchedRows) {
                if (!DataGovernanceConstants.RELATION_STATUS_DELETED.equals(row.getStatus())) {
                    matchedRow = row;
                    break;
                }
            }
        }
        Map<String, Object> existing = matchedRow == null ? null : EntityConvertUtil.toMap(matchedRow);
        if (existing != null) {
            String status = (String) existing.get("status");
            if (!DataGovernanceConstants.RELATION_STATUS_DELETED.equals(status)) {
                log.warn("关系已存在（状态：{}），拒绝新增", status);
                return false; // 重复，拒绝新增
            }
        }

        // 设置固定属性
        RelationConfig entity = new RelationConfig();
        entity.setChildTable(childTable);
        entity.setChildColumn(childColumn);
        entity.setChildTablespace(childTablespace);
        entity.setParentTable(parentTable);
        entity.setParentColumn(parentColumn);
        entity.setParentTablespace(parentTablespace);
        entity.setConfidence(1.00);
        entity.setSource(DataGovernanceConstants.SOURCE_MANUAL);
        entity.setStatus(DataGovernanceConstants.RELATION_STATUS_APPROVED);
        entity.setRelationType(relationData.get("relationType") != null ? (String) relationData.get("relationType") : "");
        entity.setDescription(relationData.get("description") != null ? (String) relationData.get("description") : "");

        relationConfigDao.insert(entity);
        log.info("关系配置插入成功");
        
        // 记录审计日志（注意：MyBatis <selectKey> 回填的 key 为 id）
        Long newRelationId = entity.getId();
        Map<String, Object> auditParams = new HashMap<>();
        auditParams.put("relationId", newRelationId != null ? newRelationId : 0L);
        auditParams.put("action", DataGovernanceConstants.REVIEW_ACTION_ADD);
        auditParams.put("description", "手动新增关系配置");
        auditParams.put("operator", getCurrentUser());
        auditParams.put("operateTime", new Date());
        auditLogDao.insertAuditLog(auditParams);
        log.info("审计日志记录成功");
        
        return true;
    }

    /**
     * 更新关系配置（只更新可编辑字段）
     *
     * <p>可编辑字段：关系类型(relationType)、备注描述(description)</p>
     * <p>锁定字段：子表/主表/字段/表空间/来源/状态/置信度不可修改</p>
     * <p>置信度仅可通过抽样检查流程升级为1.0，不可手动调整</p>
     *
     * @param relationData 关系数据
     */
    /**
     * 更新关系配置（DTO 入参版，消除 Controller 的 DTO→Map 转换）
     *
     * <p>将 DTO 字段组装为 Map 后委托给 {@link #updateRelation(Map)} 执行。</p>
     *
     * @param request 更新请求 DTO
     */
    public void updateRelation(TableRelationConfigUpdateRequest request) {
        Map<String, Object> relationData = new HashMap<>();
        relationData.put("id", request.getId());
        relationData.put("relationType", request.getRelationType());
        relationData.put("description", request.getDescription());
        updateRelation(relationData);
    }

    public void updateRelation(Map<String, Object> relationData) {
        Long id = (Long) relationData.get("id");
        Map<String, Object> existing = EntityConvertUtil.toMap(relationConfigDao.selectById(id));
        if (existing == null) return;

        RelationConfig entity = new RelationConfig();
        entity.setId(id);

        // 关系类型 — 可编辑
        if (relationData.get("relationType") != null) {
            entity.setRelationType((String) relationData.get("relationType"));
        }
        // 备注描述 — 可编辑
        if (relationData.get("description") != null) {
            entity.setDescription((String) relationData.get("description"));
        }
        // 置信度 — 不可手动调整（仅抽样检查可升级为1.0）

        relationConfigDao.update(entity);
        // 记录审计日志
        Map<String, Object> auditParams = new HashMap<>();
        auditParams.put("relationId", id);
        auditParams.put("action", DataGovernanceConstants.AUDIT_ACTION_EDIT);
        auditParams.put("description", "编辑关系配置");
        auditParams.put("operator", getCurrentUser());
        auditParams.put("operateTime", new Date());
        auditLogDao.insertAuditLog(auditParams);
    }

    /**
     * 获取关系配置列表（默认排除 DELETED 状态）
     *
     * @param statusFilter 状态过滤条件，null 表示默认排除 DELETED
     * @return 关系配置列表
     */
    public List<Map<String, Object>> getRelationList(String statusFilter) {
        List<Map<String, Object>> all = EntityConvertUtil.toMapList(relationConfigDao.selectAll());
        if (statusFilter != null && !statusFilter.isEmpty()) {
            // 按指定状态过滤
            return all.stream()
                    .filter(r -> statusFilter.equals(r.get("status")))
                    .collect(java.util.stream.Collectors.toList());
        } else {
            // 默认排除 DELETED（软删除）状态
            return all.stream()
                    .filter(r -> !DataGovernanceConstants.RELATION_STATUS_DELETED.equals(r.get("status")))
                    .collect(java.util.stream.Collectors.toList());
        }
    }

    /**
     * 查询审查历史记录（审计日志）。
     *
     * <p>支持按操作类型和关键词过滤。关键词在内存中进行模糊匹配，</p>
     * <p>搜索范围包括：relationId、action、description、operator 字段。</p>
     *
     * @param actionFilter 操作类型过滤（如 approve/reject/delete），为 null 或空时查询全部
     * @param keyword 关键词模糊搜索，为 null 或空时不做关键词过滤
     * @return 审计日志列表
     */
    public List<Map<String, Object>> getReviewHistory(String actionFilter, String keyword) {
        Map<String, Object> pageResult = getReviewHistoryByPage(actionFilter, keyword, 1, 9999);
        List<Map<String, Object>> list = (List<Map<String, Object>>) pageResult.get("list");
        return list != null ? list : new ArrayList<>();
    }

    /**
     * 分页查询审查历史（关联TABLE_RELATION_CONFIG获取表字段信息）
     */
    public Map<String, Object> getReviewHistoryByPage(String actionFilter, String keyword, int pageNum, int pageSize) {
        String action = (actionFilter != null && !actionFilter.isEmpty()) ? actionFilter : null;
        String kw = (keyword != null && !keyword.isEmpty()) ? keyword : null;
        int startRow = (pageNum - 1) * pageSize;
        int endRow = startRow + pageSize;

        List<Map<String, Object>> list = auditLogDao.selectReviewHistoryByPage(action, kw, startRow, endRow);
        int total = auditLogDao.selectReviewHistoryCount(action, kw);

        Map<String, Object> result = new HashMap<>();
        result.put("data", list);
        result.put("total", total);
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        return result;
    }

    /**
     * 获取当前操作用户（简化实现）
     *
     * <p>实际项目应从 Spring Security 上下文或 Session 中获取。</p>
     *
     * @return 当前用户
     */
    private String getCurrentUser() {
        // TODO: 实际项目应从 SecurityContext 获取当前登录用户
        return systemOperator;
    }

    /** 将 Map 列表转为 RelationConfig 实体列表（兼容内部仍使用 Map 构建关系的代码） */
    private List<RelationConfig> toEntityList(List<Map<String, Object>> mapList) {
        List<RelationConfig> result = new ArrayList<>();
        for (Map<String, Object> m : mapList) {
            RelationConfig e = new RelationConfig();
            e.setChildTable((String) m.get("childTable"));
            e.setChildColumn((String) m.get("childColumn"));
            e.setChildTablespace((String) m.get("childTablespace"));
            e.setParentTable((String) m.get("parentTable"));
            e.setParentColumn((String) m.get("parentColumn"));
            e.setParentTablespace((String) m.get("parentTablespace"));
            e.setKeyName((String) m.get("keyName"));
            Object conf = m.get("confidence");
            if (conf instanceof Double) e.setConfidence((Double) conf);
            else if (conf instanceof Number) e.setConfidence(((Number) conf).doubleValue());
            e.setSource((String) m.get("source"));
            e.setStatus((String) m.get("status"));
            e.setRelationType((String) m.get("relationType"));
            e.setDescription((String) m.get("description"));
            result.add(e);
        }
        return result;
    }

    // ========== 以下方法供 Controller 调用（CRUD 委托，避免与已有方法重名） ==========

    /**
     * 查询关系列表（Controller 入口，委托 getRelationList 实现）。
     *
     * <p>支持按状态过滤，默认排除 DELETED 状态的软删除记录。</p>
     *
     * @param statusFilter 状态过滤条件，为 null 或空字符串时默认排除 DELETED 状态
     * @return 关系配置列表
     */
    public List<Map<String, Object>> queryRelationList(String statusFilter) {
        return getRelationList(statusFilter);
    }

    /**
     * 软删除关系配置（Controller 入口，通过代理调用确保事务生效）。
     *
     * <p>将关系状态设置为 DELETED，不会物理删除数据库记录。</p>
     * <p>已删除的关系不会再被自动发现，但可通过恢复操作还原。</p>
     *
     * @param id 关系配置主键ID
     */
    public void deleteRelationById(Long id) {
        self.softDeleteRelation(id);
    }

    /**
     * 恢复已删除/已拒绝的关系配置（Controller 入口，通过代理调用确保事务生效）。
     *
     * <p>恢复逻辑与单条恢复一致：</p>
     * <ul>
     *   <li>DELETED 状态 → 恢复为 APPROVED</li>
     *   <li>REJECTED 状态 → 重新进入 PENDING 审查流程</li>
     * </ul>
     * <p>如果记录不存在，返回 success=false。</p>
     *
     * @param id 关系配置主键ID
     * @return 操作结果 Map，包含 success、message、data 等字段
     */
    public Map<String, Object> restoreRelationById(Long id) {
        Map<String, Object> existing = EntityConvertUtil.toMap(relationConfigDao.selectById(id));
        Map<String, Object> result = new HashMap<>();
        if (existing == null) {
            result.put("success", false);
            result.put("message", "记录不存在");
            return result;
        }
        self.restoreRelation(id); // 通过代理调用，确保 @Transactional 生效
        result.put("success", true);
        Map<String, Object> data = new HashMap<>();
        data.put("restored", true);
        result.put("data", data);
        result.put("message", "恢复成功");
        return result;
    }

    /**
     * 根据主键ID查询单个关系配置。
     *
     * <p>直接委托 DAO 层查询，不做任何过滤，返回原始记录（包含所有状态）。</p>
     *
     * @param id 关系配置主键ID
     * @return 关系配置记录，如果不存在则返回 null
     */
    public Map<String, Object> getRelationById(Long id) {
        return EntityConvertUtil.toMap(relationConfigDao.selectById(id));
    }

    /**
     * 批量新增关系（Controller 入口）
     *
     * @param params 参数，包含childTablespace、childTable、pairs
     * @return 操作结果，包含successCount、failCount、errors
     */
    /**
     * 批量新增关系配置（DTO 入参版，消除 Controller 的 DTO→Map 转换）
     *
     * <p>将 DTO 字段组装为 Map 后委托给 {@link #batchAdd(Map)} 执行。</p>
     *
     * @param request 批量新增请求 DTO
     * @return 操作结果
     */
    public Map<String, Object> batchAdd(RelationBatchAddRequest request) {
        Map<String, Object> params = new HashMap<>();
        params.put("childTablespace", request.getChildTablespace());
        params.put("childTable", request.getChildTable());
        params.put("pairs", request.getPairs());
        return batchAdd(params);
    }

    @SuppressWarnings("unchecked")
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchAdd(Map<String, Object> params) {
        log.info("开始批量新增关系配置");
        Map<String, Object> result = new HashMap<>();
        String childTablespace = (String) params.getOrDefault("childTablespace", "");
        String childTable = ((String) params.getOrDefault("childTable", "")).toUpperCase();
        List<Map<String, Object>> pairs = (List<Map<String, Object>>) params.get("pairs");

        // 参数校验
        if (childTablespace == null || childTablespace.isEmpty() || childTable == null || childTable.isEmpty()) {
            result.put("success", false);
            result.put("message", "子表表空间和子表不能为空");
            return result;
        }
        if (pairs == null || pairs.isEmpty()) {
            result.put("success", false);
            result.put("message", "至少需要一对字段配置");
            return result;
        }

        int successCount = 0;
        int failCount = 0;
        List<Map<String, Object>> errorResults = new ArrayList<>();

        for (int i = 0; i < pairs.size(); i++) {
            Map<String, Object> pair = pairs.get(i);
            String errorMsg = processSinglePair(pair, i, childTable, childTablespace);
            if (errorMsg == null) {
                successCount++;
            } else {
                Map<String, Object> err = new HashMap<>();
                err.put("index", i);
                err.put("message", errorMsg);
                errorResults.add(err);
                failCount++;
            }
        }

        result.put("success", true);
        Map<String, Object> data = new HashMap<>();
        data.put("successCount", successCount);
        if (failCount > 0) {
            data.put("failCount", failCount);
            data.put("errors", errorResults);
            result.put("message", "批量新增完成：成功 " + successCount + " 条，失败 " + failCount + " 条");
        } else {
            result.put("message", "批量新增完成：全部成功 " + successCount + " 条");
        }
        result.put("data", data);
        return result;
    }

    /**
     * 处理单个关系配置对：校验 → 去重 → 入库。
     * @return null 表示成功；非 null 为错误消息
     */
    private String processSinglePair(Map<String, Object> pair, int index, String childTable, String childTablespace) {
        String childColumn = ((String) pair.getOrDefault("childColumn", "")).toUpperCase();
        String parentTablespace = (String) pair.getOrDefault("parentTablespace", "");
        String parentTable = ((String) pair.getOrDefault("parentTable", "")).toUpperCase();
        String parentColumn = ((String) pair.getOrDefault("parentColumn", "")).toUpperCase();

        if (childColumn.isEmpty() || parentTablespace.isEmpty() || parentTable.isEmpty() || parentColumn.isEmpty()) {
            return "第" + (index + 1) + "行：子表字段、主表空间、主表、主表字段不能为空";
        }

        // 重复性校验（selectByChildParent 返回 List，可能含多状态历史记录；
        // 不可直接 EntityConvertUtil.toMap(list)，否则 convertValue 反序列化 START_ARRAY 抛 500）
        List<RelationConfig> matchedRows = relationConfigDao.selectByChildParent(childTable, childColumn, parentTable, parentColumn);
        RelationConfig matchedRow = null;
        if (matchedRows != null) {
            for (RelationConfig row : matchedRows) {
                if (!DataGovernanceConstants.RELATION_STATUS_DELETED.equals(row.getStatus())) {
                    matchedRow = row;
                    break;
                }
            }
        }
        if (matchedRow != null) {
            Map<String, Object> existing = EntityConvertUtil.toMap(matchedRow);
            String statusText = (String) existing.getOrDefault("status", "UNKNOWN");
            return "第" + (index + 1) + "行：该关系已存在（当前状态：" + statusText + "），请勿重复配置";
        }

        // 新增记录
        RelationConfig entity = new RelationConfig();
        entity.setChildTable(childTable);
        entity.setChildTablespace(childTablespace);
        entity.setChildColumn(childColumn);
        entity.setParentTable(parentTable);
        entity.setParentTablespace(parentTablespace);
        entity.setParentColumn(parentColumn);
        entity.setConfidence(1.0);
        entity.setSource(DataGovernanceConstants.SOURCE_MANUAL);
        entity.setStatus(DataGovernanceConstants.RELATION_STATUS_APPROVED);
        entity.setRelationType(pair.getOrDefault("relationType", "") != null ? (String) pair.getOrDefault("relationType", "") : "");
        entity.setDescription(pair.getOrDefault("description", "") != null ? (String) pair.getOrDefault("description", "") : "");
        relationConfigDao.insert(entity);
        return null;
    }

    /**
     * 获取所有抽样检查日志记录。
     *
     * <p>抽样日志记录了每次数据抽样验证的详细结果，</p>
     * <p>包括抽样数、匹配数、匹配率、置信度变化等信息。</p>
     *
     * @return 抽样检查日志列表
     */
    public List<Map<String, Object>> getSamplingLogList() {
        return samplingLogDao.selectList(new HashMap<>());
    }

    /**
     * 分页查询关系配置列表（SQL层面分页+过滤，避免全量加载后内存过滤）
     *
     * @param status 状态筛选（可选）
     * @param keyword 关键词搜索（可选，搜索表名/字段名）
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 分页结果，包含list和total
     */
    public Map<String, Object> queryRelationPage(String status, String keyword, int pageNum, int pageSize) {
        Map<String, Object> result = new HashMap<>();
        // V2.1：H2兼容方案 — 使用 selectAll + 代码层分页过滤
        // （selectPage 的 ROWNUM/ROW_NUMBER SQL 在 H2 MODE=Oracle 下不可靠）
        List<RelationConfig> allList = relationConfigDao.selectAll();

        final String kw = (keyword != null && !keyword.isEmpty()) ? keyword.toLowerCase() : null;

        // 代码层过滤
        List<RelationConfig> filtered = allList.stream()
            .filter(r -> {
                // 软删除记录（STATUS=DELETED）默认不进入关系配置清单/分页结果。
                // 仅当调用方显式传 status=DELETED 时才返回。
                if ((status == null || status.isEmpty())
                    && DataGovernanceConstants.RELATION_STATUS_DELETED.equals(r.getStatus())) {
                    return false;
                }
                if (status != null && !status.isEmpty() && !status.equals(r.getStatus())) {
                    return false;
                }
                if (kw != null) {
                    return contains(r.getChildTable(), kw)
                        || contains(r.getChildColumn(), kw)
                        || contains(r.getParentTable(), kw)
                        || contains(r.getParentColumn(), kw);
                }
                return true;
            })
            .collect(java.util.stream.Collectors.toList());

        int total = filtered.size();
        int offset = (pageNum - 1) * pageSize;
        int end = Math.min(offset + pageSize, total);
        List<RelationConfig> pageList = offset < total ? filtered.subList(offset, end) : new java.util.ArrayList<>();

        result.put("list", EntityConvertUtil.toMapList(pageList));
        result.put("total", total);
        return result;
    }

    private static boolean contains(String src, String keyword) {
        return src != null && src.toLowerCase().contains(keyword);
    }

    /**
     * 按子表查询关系（含软删除记录）
     *
     * <p>供前端字段下拉「已配置/曾配置」标记按需加载，替代前端 pageSize=9999 全量拉取。
     * 返回完整关系记录（childColumn/parentTable/parentColumn/status），
     * 前端据此构建「表对维度」与「子字段维度」的重复标记索引。</p>
     *
     * @param childTable 子表名
     * @return 该子表的所有关系
     */
    public List<Map<String, Object>> getRelationsByChildTable(String childTable) {
        if (childTable == null || childTable.trim().isEmpty()) {
            return new java.util.ArrayList<>();
        }
        final String target = childTable.trim();
        List<RelationConfig> allList = relationConfigDao.selectAll();
        List<RelationConfig> filtered = allList.stream()
            .filter(r -> r.getChildTable() != null && target.equalsIgnoreCase(r.getChildTable()))
            .collect(java.util.stream.Collectors.toList());
        return EntityConvertUtil.toMapList(filtered);
    }

    /**
     * 批量软删除关系
     *
     * @param ids 关系ID列表
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchSoftDelete(List<Long> ids) {
        log.info("开始批量软删除关系, ids={}", ids);
        Map<String, Object> result = new HashMap<>();
        try {
            relationConfigDao.batchSoftDelete(ids);
            result.put("success", true);
            result.put("message", "批量删除成功");
            Map<String, Object> data = new HashMap<>();
            data.put("count", ids.size());
            result.put("data", data);
            log.info("批量软删除关系成功, 数量: {}", ids.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
            log.error("批量软删除关系失败", e);
        }
        return result;
    }

    /**
     * 批量恢复关系
     *
     * <p>与单条恢复逻辑一致：</p>
     * <ul>
     *   <li>DELETED → APPROVED（直接恢复为已通过）</li>
     *   <li>REJECTED → PENDING（重新进入审查流程）</li>
     * </ul>
     *
     * @param ids 关系ID列表
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchRestore(List<Long> ids) {
        log.info("开始批量恢复关系, ids={}", ids);
        Map<String, Object> result = new HashMap<>();
        try {
            // 恢复已删除的为已通过
            relationConfigDao.batchUpdateStatusByCurrentStatus(
                    DataGovernanceConstants.RELATION_STATUS_DELETED,
                    DataGovernanceConstants.RELATION_STATUS_APPROVED,
                ids
            );
            // 恢复已拒绝的为待审查
            relationConfigDao.batchUpdateStatusByCurrentStatus(
                    DataGovernanceConstants.RELATION_STATUS_REJECTED,
                    DataGovernanceConstants.RELATION_STATUS_PENDING,
                ids
            );
            result.put("success", true);
            result.put("message", "批量恢复成功");
            Map<String, Object> data = new HashMap<>();
            data.put("count", ids.size());
            result.put("data", data);
            log.info("批量恢复关系成功, 数量: {}", ids.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
            log.error("批量恢复关系失败", e);
        }
        return result;
    }

    /**
     * 批量拒绝关系（设置为 REJECTED，与单条拒绝语义一致）
     *
     * @param ids 关系ID列表
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchReject(List<Long> ids) {
        log.info("开始批量拒绝关系, ids={}", ids);
        Map<String, Object> result = new HashMap<>();
        try {
            relationConfigDao.batchReject(ids);
            result.put("success", true);
            result.put("message", "批量拒绝成功");
            Map<String, Object> data = new HashMap<>();
            data.put("count", ids.size());
            result.put("data", data);
            log.info("批量拒绝关系成功, 数量: {}", ids.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
            log.error("批量拒绝关系失败", e);
        }
        return result;
    }

    /**
     * 批量审批通过关系
     *
     * @param ids 关系ID列表
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchApprove(List<Long> ids) {
        log.info("开始批量审批通过关系, ids={}", ids);
        Map<String, Object> result = new HashMap<>();
        try {
            relationConfigDao.batchApprove(ids);
            result.put("success", true);
            result.put("message", "批量审批通过成功");
            Map<String, Object> data = new HashMap<>();
            data.put("count", ids.size());
            result.put("data", data);
            log.info("批量审批通过关系成功, 数量: {}", ids.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
            log.error("批量审批通过关系失败", e);
        }
        return result;
    }

    /**
     * 导入数据库中已声明的外键约束
     *
     * <p>从 DBA_CONSTRAINTS 和 DBA_CONS_COLUMNS 查询，将这些FK关系直接导入 TABLE_RELATION_CONFIG。</p>
     * <p>导入属性：source='FK_CONSTRAINT', status='APPROVED', confidence=1.0</p>
     * <p>导入前检查是否已存在（避免重复）。</p>
     *
     * @return 导入结果，包含importedCount、skippedCount、totalCount
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importExistingFKConstraints() {
        log.info("开始导入数据库已有的外键约束");
        Map<String, Object> result = new HashMap<>();
        int skippedCount = 0;

        List<Map<String, Object>> fkConstraints = EntityConvertUtil.toMapList(qualityCheckDao.getFKConstraints(null));
        log.info("查询到 {} 条外键约束", fkConstraints.size());

        Set<String> existingRelationKeys = getExistingRelationKeys();

        // V2.0：批量收集待插入的记录，一次批量写入
        List<RelationConfig> toInsert = new ArrayList<>();

        for (Map<String, Object> fk : fkConstraints) {
            String childTable = (String) fk.get("childTable");
            String childColumn = (String) fk.get("childColumn");
            String parentTable = (String) fk.get("parentTable");
            String parentColumn = (String) fk.get("parentColumn");
            String constraintName = (String) fk.get("constraintName");
            String tablespace = (String) fk.get("tablespace");

            String forwardKey = childTable + "." + childColumn + "→" + parentTable + "." + parentColumn;
            String reverseKey = parentTable + "." + parentColumn + "→" + childTable + "." + childColumn;

            if (existingRelationKeys.contains(forwardKey) || existingRelationKeys.contains(reverseKey)) {
                skippedCount++;
                continue;
            }

            RelationConfig entity = new RelationConfig();
            entity.setChildTable(childTable);
            entity.setChildColumn(childColumn);
            entity.setChildTablespace(tablespace);
            entity.setParentTable(parentTable);
            entity.setParentColumn(parentColumn);
            entity.setParentTablespace(tablespace);
            entity.setConfidence(1.0);
            entity.setSource(DataGovernanceConstants.SOURCE_FK_CONSTRAINT);
            entity.setStatus(DataGovernanceConstants.RELATION_STATUS_APPROVED);
            entity.setKeyName(constraintName);
            entity.setRelationType("");
            entity.setDescription("从数据库外键约束导入");
            toInsert.add(entity);

            existingRelationKeys.add(forwardKey);
            existingRelationKeys.add(reverseKey);
        }

        // 批量插入
        int importedCount = 0;
        if (!toInsert.isEmpty()) {
            try {
                relationConfigDao.batchInsert(toInsert);
                importedCount = toInsert.size();
                log.info("批量导入外键约束完成: {} 条", importedCount);
            } catch (Exception e) {
                log.error("批量导入外键约束失败: {}", e.getMessage(), e);
                skippedCount += toInsert.size();
            }
        }

        result.put("importedCount", importedCount);
        result.put("skippedCount", skippedCount);
        result.put("totalCount", fkConstraints.size());
        log.info("外键约束导入完成，成功导入 {} 条，跳过 {} 条", importedCount, skippedCount);
        return result;
    }

    /**
     * 数据抽样验证关系
     *
     * <p>查询子表前100条非空FK值，查询这些值在父表PK中的存在率。</p>
     * <p>更新置信度 = 原置信度 × 0.5 + 存在率 × 0.5</p>
     *
     * @param relationId 关系ID
     * @return 验证结果，包含sampleCount、matchCount、matchRate、originalConfidence、newConfidence
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> verifyRelationBySampling(Long relationId) {
        log.info("开始数据抽样验证关系, relationId={}", relationId);
        Map<String, Object> result = new HashMap<>();

        Map<String, Object> relation = EntityConvertUtil.toMap(relationConfigDao.selectById(relationId));
        if (relation == null) {
            result.put("success", false);
            result.put("message", "未找到关系配置");
            return result;
        }

        try {
            performSamplingVerification(relation, relationId, result);
        } catch (Exception e) {
            log.error("数据抽样验证失败", e);
            // 原实现吞掉异常后正常返回：@Transactional 不会回滚，
            // 「置信度已更新、抽样日志未写入」的半写状态会被提交。
            // 改为抛业务异常（RuntimeException）→ 事务回滚，并由统一异常处理器返回 {success:false,message}。
            throw new DataGovernanceException("数据抽样验证失败：" + e.getMessage(), e);
        }

        return result;
    }

    /**
     * 执行抽样验证核心逻辑：取子表样本 → 校验父表存在性 → 计算匹配率 → 更新置信度 → 记录日志。
     */
    @SuppressWarnings("unchecked")
    private void performSamplingVerification(Map<String, Object> relation, Long relationId, Map<String, Object> result) {
        String childTable = (String) relation.get("childTable");
        String childColumn = (String) relation.get("childColumn");
        String parentTable = (String) relation.get("parentTable");
        String parentColumn = (String) relation.get("parentColumn");
        double originalConfidence = relation.get("confidence") != null
            ? ((Number) relation.get("confidence")).doubleValue() : 0.0;

        // 【安全加固】校验动态 SQL 标识符，防止 SQL 注入
        SqlIdentifierValidator.validateTableColumn(monitorOwner, childTable, childColumn);

        // 抽取子表字段样本值（最多100条）
        List<Object> sampleValues = oracleMetaDao.getSampleColumnValues(monitorOwner, childTable, childColumn, 100);
        if (sampleValues == null || sampleValues.isEmpty()) {
            result.put("success", false);
            result.put("message", "子表字段无有效数据可抽样");
            return;
        }

        // 过滤 null 值
        List<Object> validSampleValues = new ArrayList<>();
        for (Object value : sampleValues) {
            if (value != null) {
                validSampleValues.add(value);
            }
        }
        int sampleCount = validSampleValues.size();

        // 【安全加固】校验父表动态 SQL 标识符
        SqlIdentifierValidator.validateTableColumn(monitorOwner, parentTable, parentColumn);

        // 批量查询：一次性检查所有抽样值是否存在于父表
        List<Object> existingValues = oracleMetaDao.checkValuesExist(
            monitorOwner, parentTable, parentColumn, validSampleValues);
        int matchCount = existingValues != null ? existingValues.size() : 0;

        double matchRate = sampleCount > 0 ? (double) matchCount / sampleCount : 0.0;
        double newConfidence = originalConfidence * 0.5 + matchRate * 0.5;

        // 更新置信度
        relationConfigDao.updateConfidence(relationId, newConfidence);

        // 记录抽样日志
        Map<String, Object> samplingLog = new HashMap<>();
        samplingLog.put("relationId", relationId);
        samplingLog.put("sampleCount", sampleCount);
        samplingLog.put("matchCount", matchCount);
        samplingLog.put("matchRate", matchRate);
        samplingLog.put("oldConfidence", originalConfidence);
        samplingLog.put("newConfidence", newConfidence);
        samplingLog.put("checkResult", matchRate >= 0.8
                ? DataGovernanceConstants.CHECK_RESULT_PASSED : DataGovernanceConstants.CHECK_RESULT_DEGRADED);
        samplingLog.put("operator", getCurrentUser());
        samplingLogDao.insert(samplingLog);

        result.put("success", true);
        result.put("sampleCount", sampleCount);
        result.put("matchCount", matchCount);
        result.put("matchRate", matchRate);
        result.put("originalConfidence", originalConfidence);
        result.put("newConfidence", newConfidence);
        log.info("数据抽样验证完成, 抽样数: {}, 匹配数: {}, 匹配率: {}, 新置信度: {}",
            sampleCount, matchCount, matchRate, newConfidence);
    }

    // ====== SQL脚本解析采集血缘 ======

    /** SQL中提取 INSERT INTO 目标表的正则 */
    private static final java.util.regex.Pattern SQL_INSERT_TARGET =
            java.util.regex.Pattern.compile("INSERT\\s+(?:INTO|OVERWRITE\\s+TABLE)\\s+(\\w+)", java.util.regex.Pattern.CASE_INSENSITIVE);

    /** SQL中提取 FROM/JOIN 源表的正则 */
    private static final java.util.regex.Pattern SQL_SOURCE_TABLE =
            java.util.regex.Pattern.compile("(?:FROM|JOIN)\\s+(\\w+)", java.util.regex.Pattern.CASE_INSENSITIVE);

    /**
     * 从ETL SQL脚本中解析表级血缘关系
     *
     * <p>解析 INSERT INTO ... SELECT ... FROM ... JOIN ... 语句，
     * 提取目标表（INSERT INTO的表）和源表（FROM/JOIN的表），
     * 为每个 源表→目标表 对创建一条血缘关系记录。</p>
     *
     * <p>血缘方向：源表是parent（被引用），目标表是child（产出物）。
     * 置信度0.9（SQL脚本显式声明），source=SQL_PARSE，status=APPROVED。</p>
     *
     * @param sqlText ETL SQL脚本内容（可含多条INSERT语句）
     * @return 解析结果统计
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> discoverFromSqlScript(String sqlText) {
        log.info("开始从SQL脚本解析血缘关系, sql长度={}", sqlText == null ? 0 : sqlText.length());
        Map<String, Object> result = new HashMap<>();

        if (sqlText == null || sqlText.trim().isEmpty()) {
            result.put("parsedCount", 0);
            result.put("skippedCount", 0);
            result.put("totalCount", 0);
            result.put("message", "SQL脚本为空");
            return result;
        }

        // 按分号拆分多条SQL语句
        String[] statements = sqlText.split(";");
        Set<String> existingRelationKeys = getExistingRelationKeys();
        List<RelationConfig> toInsert = new ArrayList<>();
        int parsedCount = 0;
        int skippedCount = 0;

        for (String stmt : statements) {
            stmt = stmt.trim();
            if (stmt.isEmpty()) continue;

            // 提取目标表
            List<String> targetTables = extractTables(stmt, SQL_INSERT_TARGET);
            if (targetTables.isEmpty()) continue;

            // 提取源表
            List<String> sourceTables = extractTables(stmt, SQL_SOURCE_TABLE);
            // 排除目标表自身
            sourceTables.removeAll(targetTables);
            if (sourceTables.isEmpty()) continue;

            // 为每个 源表→目标表 对创建血缘关系
            for (String targetTable : targetTables) {
                String target = targetTable.toUpperCase();
                for (String sourceTable : sourceTables) {
                    String source = sourceTable.toUpperCase();

                    // 去重：检查是否已存在
                    String forwardKey = source + ".→" + target + ".";
                    String reverseKey = target + ".→" + source + ".";
                    if (existingRelationKeys.contains(forwardKey) || existingRelationKeys.contains(reverseKey)) {
                        skippedCount++;
                        continue;
                    }

                    RelationConfig entity = new RelationConfig();
                    // 源表是parent（被引用的数据来源），目标表是child（产出的结果表）
                    entity.setParentTable(source);
                    entity.setParentColumn("");
                    entity.setParentTablespace("");
                    entity.setChildTable(target);
                    entity.setChildColumn("");
                    entity.setChildTablespace("");
                    entity.setConfidence(0.90);
                    entity.setSource(DataGovernanceConstants.SOURCE_SQL_PARSE);
                    entity.setStatus(DataGovernanceConstants.RELATION_STATUS_APPROVED);
                    entity.setKeyName("");
                    entity.setRelationType("SQL_DERIVED");
                    entity.setDescription("从SQL脚本解析：INSERT INTO " + target + " ... FROM " + source);
                    toInsert.add(entity);

                    existingRelationKeys.add(forwardKey);
                    existingRelationKeys.add(reverseKey);
                    parsedCount++;
                }
            }
        }

        // 批量插入
        int importedCount = 0;
        if (!toInsert.isEmpty()) {
            try {
                relationConfigDao.batchInsert(toInsert);
                importedCount = toInsert.size();
                log.info("SQL脚本解析血缘导入完成: {} 条", importedCount);
            } catch (Exception e) {
                log.error("SQL脚本解析血缘批量插入失败: {}", e.getMessage(), e);
                skippedCount += toInsert.size();
            }
        }

        result.put("parsedCount", importedCount);
        result.put("skippedCount", skippedCount);
        result.put("totalCount", importedCount + skippedCount);
        result.put("message", "解析完成：导入 " + importedCount + " 条，跳过 " + skippedCount + " 条");
        log.info("SQL脚本解析血缘完成，导入 {} 条，跳过 {} 条", importedCount, skippedCount);
        return result;
    }

    /**
     * 从SQL语句中提取表名
     */
    private List<String> extractTables(String sql, java.util.regex.Pattern pattern) {
        List<String> tables = new ArrayList<>();
        java.util.regex.Matcher matcher = pattern.matcher(sql);
        while (matcher.find()) {
            String table = matcher.group(1).toUpperCase();
            if (!tables.contains(table)) {
                tables.add(table);
            }
        }
        return tables;
    }
}
