package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceConstants;
import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.dao.DataSubscriptionDao;
import avicit.form.datagovernance.dao.QualityCheckDao;
import avicit.form.datagovernance.dao.SchemaMonitorDao;
import avicit.form.datagovernance.entity.DataSubscription;
import avicit.form.datagovernance.entity.AllColumnsInfo;
import avicit.form.datagovernance.entity.ChangeLog;
import avicit.form.datagovernance.entity.DataSubscription;
import avicit.form.datagovernance.entity.TableSchemaSnapshot;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Objects;
import java.util.Date;
import java.util.concurrent.CompletableFuture;
import com.baomidou.dynamic.datasource.annotation.DS;

@Service
@DS("lcqd")
public class SchemaMonitorService implements ISchemaMonitorService {

    private static final Logger log = LoggerFactory.getLogger(SchemaMonitorService.class);

    /** 复用 Jackson ObjectMapper，避免自定义 JSON 序列化的脆弱性 */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final String SCOPE_TABLESPACE = "TABLESPACE";
    private static final String SCOPE_TABLE = "TABLE";

    @Value("${datagov.monitor-owner:LCQD}")
    private String monitorOwner;

    @Autowired
    private SchemaMonitorDao schemaMonitorDao;

    @Autowired
    private DataSubscriptionDao dataSubscriptionDao;

    @Autowired
    private QualityCheckDao qualityCheckDao;

    @Autowired
    private QualityCheckService qualityCheckService;

    @Autowired
    private LineageService lineageService;

    @Autowired
    private ChangeNotificationService changeNotificationService;

    @Autowired
    private GovernanceCalendarService governanceCalendarService;

    /** 元数据自动采集发现的新表 → 自动登记到业务元数据（P1-1） */
    @Autowired
    private TableBusinessMetaService tableBusinessMetaService;

    /** 定时任务开关与执行记录（系统设置页启停真正生效） */
    @Autowired
    private SchedulerControlService schedulerControlService;

    /**
     * 每日结构检查定时任务（由 Spring @Scheduled 驱动）。
     *
     * <p>核心流程：</p>
     * <ol>
     *   <li>抓取当前数据库 Schema 结构（所有表的所有字段）</li>
     *   <li>与上一次快照对比，检测变更（新增字段、删除字段、类型修改）</li>
     *   <li>对每个变更计算影响评估（影响级别、受影响表、建议）</li>
     *   <li>记录变更日志到数据库</li>
     *   <li>更新快照为当前状态</li>
     *   <li>异步触发质量检查</li>
     * </ol>
     * <p>该方法的调度 cron 表达式可通过 {@code datagov.monitor.cron} 配置项调整，</p>
     * <p>默认为每日凌晨3点执行。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    @Scheduled(cron = "${datagov.monitor.cron:0 0 3 * * ?}")
    public void dailyCheck() {
        // 系统设置页的启停开关真正生效（原实现只改表，不拦任务）
        if (!schedulerControlService.isJobEnabled(SchedulerControlService.JOB_SCHEMA_MONITOR)) {
            log.info("结构检查任务已在系统设置中禁用，跳过本次执行");
            return;
        }
        log.info("开始每日结构检查");
        Map<String, Object> result = compareSnapshots(null);
        log.info("每日结构检查完成: {}", result);
        syncGovernanceCalendar("每日结构检查", null, result);
        runQualityCheckAsync();
        schedulerControlService.markJobRun(SchedulerControlService.JOB_SCHEMA_MONITOR);
    }

    /**
     * 按指定范围执行变更检查。
     *
     * <p>根据 {@code scopeType} 和 {@code scopeConfig} 过滤目标表集合，</p>
     * <p>仅对范围内的表进行快照比对、差异记录和影响评估。</p>
     *
     * @param scopeType   范围类型：ALL（全量）、TABLESPACE（按表空间）、TABLE（按表）
     * @param scopeConfig 范围配置：TABLESPACE 时为表空间名列表，TABLE 时为表名列表（JSON 数组格式）
     * @return 包含 changesFound（变更数量）和 checkedTables（检查的表数量）的结果 Map
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> runChangeCheck(String scopeType, String scopeConfig) {
        log.info("开始范围变更检查: scopeType={}", scopeType);
        List<String> targetTables = resolveScopeTables(scopeType, scopeConfig);
        log.info("解析到目标表: {} 张", targetTables != null ? targetTables.size() : 0);
        Map<String, Object> result = compareSnapshots(targetTables);
        log.info("范围变更检查完成: {}", result);
        syncGovernanceCalendar("范围结构检查", scopeType, result);
        return result;
    }

    /**
     * 执行快照比对核心逻辑。
     *
     * <p>当 {@code targetTables} 为 {@code null} 时执行全量检查；</p>
     * <p>否则仅对指定的目标表进行变更检测、差异写入和快照增量更新。</p>
     *
     * @param targetTables 目标表名列表，null 表示全量
     * @return 包含 changesFound 和 checkedTables 的结果 Map
     */
    private Map<String, Object> compareSnapshots(List<String> targetTables) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> currentSchema = fetchCurrentSchema();

        if (targetTables != null && !targetTables.isEmpty()) {
            Set<String> tableSet = new HashSet<>(targetTables);
            List<Map<String, Object>> filtered = new ArrayList<>();
            for (Map<String, Object> col : currentSchema) {
                if (tableSet.contains(col.get("tableName"))) {
                    filtered.add(col);
                }
            }
            currentSchema = filtered;
        }

        // P2-3：getActiveSnapshots 返回 List<TableSchemaSnapshot>，按需过滤目标表
        List<TableSchemaSnapshot> previousSnapshotList = schemaMonitorDao.getActiveSnapshots();
        // 首次采集（无历史快照）：不做差异检测，否则所有表的所有字段都会被记成“新增字段”
        boolean firstRun = previousSnapshotList == null || previousSnapshotList.isEmpty();
        List<Map<String, Object>> previousSnapshot = new ArrayList<>(previousSnapshotList.size());
        if (targetTables != null && !targetTables.isEmpty()) {
            Set<String> tableSet = new HashSet<>(targetTables);
            for (TableSchemaSnapshot snap : previousSnapshotList) {
                if (tableSet.contains(snap.getTableName())) {
                    previousSnapshot.add(snapshotToMap(snap));
                }
            }
        } else {
            for (TableSchemaSnapshot snap : previousSnapshotList) {
                previousSnapshot.add(snapshotToMap(snap));
            }
        }

        int checkedTables = countDistinctTables(currentSchema);
        List<ChangeLog> changes = firstRun ? new ArrayList<>() : detectChanges(currentSchema, previousSnapshot);
        log.info("检测到变更: {} 条（首次采集={}）", changes.size(), firstRun);

        // 批量构建影响分析并批量插入，避免逐条 insert 带来的网络往返开销
        List<ChangeLog> batchLogs = new ArrayList<>(changes.size());
        for (ChangeLog change : changes) {
            String impactInfo = calculateChangeImpact(change);
            change.setImpactInfo(impactInfo);
            batchLogs.add(change);
        }
        if (!batchLogs.isEmpty()) {
            schemaMonitorDao.batchInsertChangeLogs(batchLogs);
        }

        // ===== P1-1：新表自动登记到业务元数据 =====
        // 首次采集登记全部表；增量采集只登记 ADD_TABLE 变更涉及的表。
        // 已登记的表不会被覆盖（见 TableBusinessMetaService.registerDiscoveredTables）。
        Set<String> newTables = new LinkedHashSet<>();
        if (firstRun) {
            newTables.addAll(distinctTableNames(currentSchema));
        } else {
            for (ChangeLog change : changes) {
                if (DataGovernanceConstants.CHANGE_TYPE_ADD_TABLE.equals(change.getChangeType())
                        && change.getTableName() != null) {
                    newTables.add(change.getTableName());
                }
            }
        }
        int registeredTables = 0;
        if (!newTables.isEmpty()) {
            try {
                registeredTables = tableBusinessMetaService.registerDiscoveredTables(new ArrayList<>(newTables));
            } catch (Exception e) {
                log.warn("自动登记业务元数据失败: {}", e.getMessage());
            }
        }

        if (targetTables != null && !targetTables.isEmpty()) {
            updateSnapshotForTables(currentSchema, targetTables);
        } else {
            updateSnapshot(currentSchema);
        }
        log.info("快照更新完成");

        result.put("changesFound", changes.size());
        result.put("checkedTables", checkedTables);
        result.put("registeredTables", registeredTables);
        result.put("firstRun", firstRun);
        return result;
    }

    /**
     * 根据范围类型和配置解析目标表集合。
     */
    private List<String> resolveScopeTables(String scopeType, String scopeConfig) {
        if (scopeType == null) {
            return null;
        }
        if (DataGovernanceConstants.STATUS_ALL.equals(scopeType)) {
            return null;
        }
        List<String> tables = new ArrayList<>();
        if (scopeType.equals(SCOPE_TABLESPACE) && scopeConfig != null) {
            try {
                String[] spaces = scopeConfig.replace("[", "").replace("]", "").replace("\"", "").replace(" ", "").split(",");
                List<AllColumnsInfo> allTables = qualityCheckDao.getAllColumnsWithTableInfo(null);
                Set<String> tableSet = new LinkedHashSet<>();
                for (String space : spaces) {
                    for (AllColumnsInfo col : allTables) {
                        String colTs = col.getTablespace();
                        if (colTs != null && colTs.equals(space)) {
                            tableSet.add(col.getTableName());
                        }
                    }
                }
                tables.addAll(tableSet);
            } catch (Exception e) {
                log.warn("解析TABLESPACE范围失败: {}", e.getMessage());
            }
        } else if (scopeType.equals(SCOPE_TABLE) && scopeConfig != null) {
            try {
                String[] entries = scopeConfig.replace("[", "").replace("]", "").replace("\"", "").replace(" ", "").split(",");
                for (String entry : entries) {
                    if (entry.contains("tn")) {
                        int start = entry.indexOf("\"tn\":\"") + 6;
                        int end = entry.indexOf("\"", start + 1);
                        if (start > 5 && end > start) {
                            tables.add(entry.substring(start, end));
                        }
                    } else if (!entry.isEmpty()) {
                        tables.add(entry);
                    }
                }
            } catch (Exception e) {
                log.warn("解析TABLE范围失败: {}", e.getMessage());
            }
        }
        return tables;
    }

    /**
     * 统计不重复表数量。
     */
    private int countDistinctTables(List<Map<String, Object>> schema) {
        Set<String> tables = new HashSet<>();
        for (Map<String, Object> col : schema) {
            String tn = (String) col.get("tableName");
            if (tn != null) {
                tables.add(tn);
            }
        }
        return tables.size();
    }

    /** 提取去重后的表名集合（保留顺序，供新表登记使用） */
    private Set<String> distinctTableNames(List<Map<String, Object>> schema) {
        Set<String> tables = new LinkedHashSet<>();
        for (Map<String, Object> col : schema) {
            String tn = (String) col.get("tableName");
            if (tn != null && !tn.trim().isEmpty()) {
                tables.add(tn.trim());
            }
        }
        return tables;
    }

    /**
     * 增量更新快照：仅删除并重新插入目标表的快照记录。
     */
    private void updateSnapshotForTables(List<Map<String, Object>> currentSchema, List<String> targetTables) {
        Set<String> tableSet = new HashSet<>(targetTables);
        // P2-3：getActiveSnapshots 返回 List<TableSchemaSnapshot>
        List<TableSchemaSnapshot> oldSnapshots = schemaMonitorDao.getActiveSnapshots();
        // 收集需要标记删除的 ID，使用 IN 批量操作替代逐条 delete
        List<Long> idsToDelete = new ArrayList<>();
        for (TableSchemaSnapshot snapshot : oldSnapshots) {
            String tn = snapshot.getTableName();
            if (tableSet.contains(tn)) {
                idsToDelete.add(snapshot.getId());
            }
        }
        if (!idsToDelete.isEmpty()) {
            schemaMonitorDao.batchMarkSnapshotDeleted(idsToDelete);
        }

        List<TableSchemaSnapshot> snapshotList = new ArrayList<>();
        for (Map<String, Object> colInfo : currentSchema) {
            TableSchemaSnapshot snap = new TableSchemaSnapshot();
            snap.setTableOwner(monitorOwner);
            snap.setTableName((String) colInfo.get("tableName"));
            snap.setTablespaceName((String) colInfo.get("tablespace"));
            snap.setColumnName((String) colInfo.get("columnName"));
            snap.setDataType((String) colInfo.get("dataType"));
            snap.setDataLength((Integer) colInfo.get("dataLength"));
            snap.setNullable((String) colInfo.get("nullable"));
            snap.setComments((String) colInfo.get("comments"));
            snapshotList.add(snap);
        }

        if (!snapshotList.isEmpty()) {
            schemaMonitorDao.batchInsertSnapshot(snapshotList);
            log.debug("已增量插入 {} 个快照记录", snapshotList.size());
        }
    }

    /**
     * 异步执行质量检查。
     *
     * <p>由 {@link #dailyCheck()} 在快照更新后触发，异步运行以避免阻塞主流程。</p>
     * <p>执行失败不会影响每日结构检查的完成状态，仅记录错误日志。</p>
     */
    @Async
    public void runQualityCheckAsync() {
        log.info("异步开始质量检查");
        try {
            qualityCheckService.runQualityCheck("ALL", null, null, "SYSTEM");
            log.info("异步质量检查完成");
        } catch (Exception e) {
            log.error("异步质量检查失败: {}", e.getMessage(), e);
        }
    }

    private List<Map<String, Object>> fetchCurrentSchema() {
        log.debug("获取当前数据库结构");
        List<AllColumnsInfo> schema = qualityCheckDao.getAllColumnsWithTableInfo(null);
        List<Map<String, Object>> result = new ArrayList<>();
        for (AllColumnsInfo col : schema) {
            Map<String, Object> m = new HashMap<>();
            m.put("tableName", col.getTableName());
            m.put("columnName", col.getColumnName());
            m.put("dataType", col.getDataType());
            m.put("dataLength", col.getDataLength());
            m.put("nullable", col.getNullable());
            m.put("comments", col.getComments());
            m.put("tablespace", col.getTablespace());
            result.add(m);
        }
        log.debug("获取到 {} 条字段记录", result.size());
        return result;
    }

    private List<ChangeLog> detectChanges(List<Map<String, Object>> current, List<Map<String, Object>> previous) {
        log.debug("开始检测结构变更");
        List<ChangeLog> changes = new ArrayList<>();

        Map<String, Set<String>> currentTables = new HashMap<>();
        Map<String, Map<String, String>> currentColumnTypes = new HashMap<>();
        buildSchemaIndex(current, currentTables, currentColumnTypes);

        Map<String, Set<String>> previousTables = new HashMap<>();
        Map<String, Map<String, String>> previousColumnTypes = new HashMap<>();
        buildSchemaIndex(previous, previousTables, previousColumnTypes);

        Set<String> allTableNames = new HashSet<>();
        allTableNames.addAll(currentTables.keySet());
        allTableNames.addAll(previousTables.keySet());

        for (String tableName : allTableNames) {
            Set<String> currentCols = currentTables.getOrDefault(tableName, new HashSet<>());
            Set<String> previousCols = previousTables.getOrDefault(tableName, new HashSet<>());
            Map<String, String> currentTypes = currentColumnTypes.getOrDefault(tableName, new HashMap<>());
            Map<String, String> previousTypes = previousColumnTypes.getOrDefault(tableName, new HashMap<>());

            // 表级变更（P1-1 补）：原实现只产出列级事件，新表会表现为“所有列都新增”，
            // 无法据此自动登记元数据，也没有“表消失”的告警。
            if (previousCols.isEmpty() && !currentCols.isEmpty()) {
                ChangeLog addTable = new ChangeLog();
                addTable.setTableName(tableName);
                addTable.setChangeType(DataGovernanceConstants.CHANGE_TYPE_ADD_TABLE);
                changes.add(addTable);
                log.info("检测到新增表: {}", tableName);
            } else if (currentCols.isEmpty() && !previousCols.isEmpty()) {
                ChangeLog dropTable = new ChangeLog();
                dropTable.setTableName(tableName);
                dropTable.setChangeType(DataGovernanceConstants.CHANGE_TYPE_DROP_TABLE);
                changes.add(dropTable);
                log.info("检测到删除表: {}", tableName);
            }

            detectAddedColumns(tableName, currentCols, previousCols, currentTypes, changes);
            detectDroppedColumns(tableName, currentCols, previousCols, previousTypes, changes);
            detectTypeModifications(tableName, currentCols, previousCols, currentTypes, previousTypes, changes);
        }

        log.debug("检测到 {} 条变更", changes.size());
        return changes;
    }

    /** 将列信息列表构建为 表→列集合 和 表→列类型映射 的索引。 */
    private void buildSchemaIndex(List<Map<String, Object>> colInfoList,
            Map<String, Set<String>> tableMap, Map<String, Map<String, String>> typeMap) {
        for (Map<String, Object> colInfo : colInfoList) {
            String tableName = (String) colInfo.get("tableName");
            String columnName = (String) colInfo.get("columnName");
            String dataType = (String) colInfo.get("dataType");
            tableMap.computeIfAbsent(tableName, k -> new HashSet<>()).add(columnName);
            typeMap.computeIfAbsent(tableName, k -> new HashMap<>()).put(columnName, dataType);
        }
    }

    /**
     * TableSchemaSnapshot → Map 适配（P2-3 过渡期使用）
     *
     * <p>detectChanges/buildSchemaIndex 等方法签名仍以 List&lt;Map&gt; 接收列信息，
     * 此方法将强类型快照转换为 Map，保持上下游签名兼容。</p>
     */
    private Map<String, Object> snapshotToMap(TableSchemaSnapshot snap) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", snap.getId());
        map.put("tableOwner", snap.getTableOwner());
        map.put("tableName", snap.getTableName());
        map.put("tablespaceName", snap.getTablespaceName());
        map.put("columnName", snap.getColumnName());
        map.put("dataType", snap.getDataType());
        map.put("dataLength", snap.getDataLength());
        map.put("nullable", snap.getNullable());
        map.put("comments", snap.getComments());
        map.put("snapshotTime", snap.getSnapshotTime());
        map.put("isDeleted", snap.getIsDeleted());
        return map;
    }

    /** 检测新增字段。 */
    private void detectAddedColumns(String tableName, Set<String> currentCols, Set<String> previousCols,
            Map<String, String> currentTypes, List<ChangeLog> changes) {
        for (String colName : currentCols) {
            if (!previousCols.contains(colName)) {
                ChangeLog change = new ChangeLog();
                change.setTableName(tableName);
                change.setColumnName(colName);
                change.setChangeType(DataGovernanceConstants.CHANGE_TYPE_ADD_COLUMN);
                change.setOldValue(null);
                change.setNewValue(currentTypes.get(colName));
                changes.add(change);
                log.info("检测到新增字段: {}.{}", tableName, colName);
            }
        }
    }

    /** 检测删除字段。 */
    private void detectDroppedColumns(String tableName, Set<String> currentCols, Set<String> previousCols,
            Map<String, String> previousTypes, List<ChangeLog> changes) {
        for (String colName : previousCols) {
            if (!currentCols.contains(colName)) {
                ChangeLog change = new ChangeLog();
                change.setTableName(tableName);
                change.setColumnName(colName);
                change.setChangeType(DataGovernanceConstants.CHANGE_TYPE_DROP_COLUMN);
                change.setOldValue(previousTypes.get(colName));
                change.setNewValue(null);
                changes.add(change);
                log.info("检测到删除字段: {}.{}", tableName, colName);
            }
        }
    }

    /** 检测字段类型变更。 */
    private void detectTypeModifications(String tableName, Set<String> currentCols, Set<String> previousCols,
            Map<String, String> currentTypes, Map<String, String> previousTypes, List<ChangeLog> changes) {
        for (String colName : currentCols) {
            if (previousCols.contains(colName)) {
                String currentType = currentTypes.get(colName);
                String previousType = previousTypes.get(colName);
                if (currentType != null && !currentType.equals(previousType)) {
                    ChangeLog change = new ChangeLog();
                    change.setTableName(tableName);
                    change.setColumnName(colName);
                    change.setChangeType(DataGovernanceConstants.CHANGE_TYPE_MODIFY_TYPE);
                    change.setOldValue(previousType);
                    change.setNewValue(currentType);
                    changes.add(change);
                    log.info("检测到类型修改: {}.{} {} -> {}", tableName, colName, previousType, currentType);
                }
            }
        }
    }

    private void updateSnapshot(List<Map<String, Object>> currentSchema) {
        log.debug("开始更新快照");

        // P2-3：getActiveSnapshots 返回 List<TableSchemaSnapshot>
        List<TableSchemaSnapshot> oldSnapshots = schemaMonitorDao.getActiveSnapshots();
        // 收集所有旧快照 ID，使用 IN 批量删除替代逐条操作
        List<Long> idsToDelete = new ArrayList<>(oldSnapshots.size());
        for (TableSchemaSnapshot snapshot : oldSnapshots) {
            idsToDelete.add(snapshot.getId());
        }
        if (!idsToDelete.isEmpty()) {
            schemaMonitorDao.batchMarkSnapshotDeleted(idsToDelete);
        }
        log.debug("已标记 {} 个旧快照为删除", idsToDelete.size());

        List<TableSchemaSnapshot> snapshotList = new ArrayList<>();
        for (Map<String, Object> colInfo : currentSchema) {
            TableSchemaSnapshot snapshot = new TableSchemaSnapshot();
            snapshot.setTableOwner(monitorOwner);
            snapshot.setTableName((String) colInfo.get("tableName"));
            snapshot.setTablespaceName((String) colInfo.get("tablespace"));
            snapshot.setColumnName((String) colInfo.get("columnName"));
            snapshot.setDataType((String) colInfo.get("dataType"));
            snapshot.setDataLength((Integer) colInfo.get("dataLength"));
            snapshot.setNullable((String) colInfo.get("nullable"));
            snapshot.setComments((String) colInfo.get("comments"));
            snapshotList.add(snapshot);
        }

        if (!snapshotList.isEmpty()) {
            schemaMonitorDao.batchInsertSnapshot(snapshotList);
            log.debug("已批量插入 {} 个新快照记录", snapshotList.size());
        }
    }

    private String calculateChangeImpact(ChangeLog change) {
        try {
            String tableName = change.getTableName();
            String changeType = change.getChangeType();
            if (tableName == null || tableName.isEmpty()) {
                return null;
            }

            List<Map<String, Object>> downstream = lineageService.getLineageDownstream(tableName, 10);

            Set<String> affectedTableSet = new HashSet<>();
            Set<String> affectedSpaces = new HashSet<>();
            List<Map<String, Object>> affectedTableList = new ArrayList<>();
            int maxDepth = 0;
            boolean hasCycle = false;

            // 单次遍历完成所有信息收集，避免第二次冗余循环
            for (Map<String, Object> node : downstream) {
                String tName = String.valueOf(node.getOrDefault("tableName", ""));
                if (!Objects.equals(tableName, tName)) {
                    if (affectedTableSet.add(tName)) {
                        Map<String, Object> tableInfo = new HashMap<>();
                        tableInfo.put("tableName", tName);
                        tableInfo.put("tablespace", node.getOrDefault("tablespace", ""));
                        tableInfo.put("depth", node.getOrDefault("depth", 0));
                        tableInfo.put("fkColumn", node.getOrDefault("parentColumn", ""));
                        affectedTableList.add(tableInfo);
                    }
                }
                String ts = String.valueOf(node.getOrDefault("tablespace", ""));
                if (!ts.isEmpty()) {
                    affectedSpaces.add(ts);
                }
                Object depthObj = node.get(DataGovernanceConstants.DEPTH);
                if (depthObj != null && depthObj instanceof Number) {
                    int d = ((Number) depthObj).intValue();
                    if (d > maxDepth) maxDepth = d;
                }
                if (Boolean.TRUE.equals(node.get(DataGovernanceConstants.IS_CYCLE)) || DataGovernanceConstants.STRING_ONE.equals(String.valueOf(node.get(DataGovernanceConstants.IS_CYCLE)))) {
                    hasCycle = true;
                }
            }

            String impactLevel = assessImpactLevel(changeType, affectedTableList.size(), maxDepth);
            String suggestion = generateSuggestion(changeType, impactLevel, affectedTableList.size());

            Map<String, Object> impact = new HashMap<>();
            impact.put("impactLevel", impactLevel);
            impact.put("affectedTableCount", affectedTableList.size());
            impact.put("crossTablespaceCount", affectedSpaces.size() > 1 ? affectedSpaces.size() - 1 : 0);
            impact.put("maxDepth", maxDepth);
            impact.put("hasCycle", hasCycle);
            impact.put("affectedTables", affectedTableList);
            impact.put("suggestion", suggestion);

            // 使用 Jackson ObjectMapper 替代自定义序列化，更可靠且性能更优
            return OBJECT_MAPPER.writeValueAsString(impact);
        } catch (Exception e) {
            log.warn("计算变更影响评估失败: tableName={}, error={}", change.getTableName(), e.getMessage());
            return null;
        }
    }

    private String assessImpactLevel(String changeType, int affectedCount, int maxDepth) {
        if (DataGovernanceConstants.CHANGE_TYPE_DROP_COLUMN.equals(changeType) || DataGovernanceConstants.CHANGE_TYPE_DROP_TABLE.equals(changeType)) {
            return DataGovernanceConstants.IMPACT_LEVEL_HIGH;
        }
        if (DataGovernanceConstants.CHANGE_TYPE_MODIFY_TYPE.equals(changeType)) {
            return affectedCount > 0 ? DataGovernanceConstants.IMPACT_LEVEL_MEDIUM : DataGovernanceConstants.IMPACT_LEVEL_LOW;
        }
        if (DataGovernanceConstants.CHANGE_TYPE_ADD_COLUMN.equals(changeType) || DataGovernanceConstants.CHANGE_TYPE_ADD_TABLE.equals(changeType)) {
            return DataGovernanceConstants.IMPACT_LEVEL_LOW;
        }
        if (affectedCount >= 10 || maxDepth >= 5) {
            return DataGovernanceConstants.IMPACT_LEVEL_HIGH;
        }
        if (affectedCount >= 3 || maxDepth >= 3) {
            return DataGovernanceConstants.IMPACT_LEVEL_MEDIUM;
        }
        return DataGovernanceConstants.IMPACT_LEVEL_LOW;
    }

    private String generateSuggestion(String changeType, String impactLevel, int affectedCount) {
        StringBuilder sb = new StringBuilder();
        if (DataGovernanceConstants.IMPACT_LEVEL_HIGH.equals(impactLevel)) {
            sb.append("高影响：");
            if (DataGovernanceConstants.CHANGE_TYPE_DROP_COLUMN.equals(changeType) || DataGovernanceConstants.CHANGE_TYPE_DROP_TABLE.equals(changeType)) {
                sb.append("删除操作可能导致下游表数据关联失败，");
            }
            sb.append("建议通知下游业务团队同步评估影响");
        } else if (DataGovernanceConstants.IMPACT_LEVEL_MEDIUM.equals(impactLevel)) {
            sb.append("中影响：");
            if (DataGovernanceConstants.CHANGE_TYPE_MODIFY_TYPE.equals(changeType)) {
                sb.append("字段类型变更可能影响下游查询和插入逻辑，");
            }
            sb.append("建议确认下游系统兼容性");
        } else {
            sb.append("低影响：");
            if (affectedCount == 0) {
                sb.append("暂无下游依赖表");
            } else {
                sb.append("新增操作一般不破坏下游逻辑");
            }
        }
        return sb.toString();
    }


    // ========== 变更日志 CRUD ==========

    /**
     * 查询变更日志列表。
     *
     * <p>委托 DAO 层查询，支持通过 ChangeLog entity 传递过滤条件。</p>
     *
     * @param entity 查询参数，可包含 tableName、changeType、days 等过滤条件
     * @return 变更日志列表
     */
    public List<ChangeLog> getChangeLogs(ChangeLog entity) {
        return schemaMonitorDao.getChangeLogs(entity);
    }

    /**
     * 分页查询变更日志。
     *
     * <p>在查询参数基础上增加分页控制，entity 中需包含 pageNum 和 pageSize 字段。</p>
     *
     * @param entity 查询参数，需包含：
     *               <ul>
     *                 <li>{@code pageNum} — 页码，从1开始</li>
     *                 <li>{@code pageSize} — 每页条数</li>
     *                 <li>可选过滤条件：tableName、changeType、weeks、status、keyword</li>
     *               </ul>
     * @return 当前页的变更日志列表
     */
    public List<ChangeLog> getChangeLogsByPage(ChangeLog entity) {
        return schemaMonitorDao.getChangeLogsByPage(entity);
    }

    /**
     * 统计变更日志总数。
     *
     * @param entity 查询参数（与 getChangeLogs 一致），用于过滤后统计
     * @return 符合条件的变更日志总数
     */
    public int countChangeLogs(ChangeLog entity) {
        return schemaMonitorDao.countChangeLogs(entity);
    }

    /**
     * 确认一条变更记录。
     *
     * <p>用户确认该结构变更是预期的，记录确认操作。</p>
     *
     * @param entity 操作参数，需包含变更记录ID等标识信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void confirmChange(ChangeLog entity) {
        schemaMonitorDao.confirmChange(entity);
        try {
            Long id = entity.getId();
            ChangeLog changeLog = schemaMonitorDao.getChangeLogById(id);
            if (changeLog != null) {
                changeNotificationService.notifySubscribers(
                    changeLog.getTableName(),
                    changeLog.getTablespaceName(),
                    changeLog.getChangeType(),
                    changeLog.getColumnName()
                );
            }
        } catch (Exception e) {
            log.warn("变更通知hook失败: {}", e.getMessage());
        }
    }

    /**
     * 对一条变更记录标记异议。
     *
     * <p>用户认为该结构变更有问题，需要进一步审查。</p>
     *
     * @param entity 操作参数，需包含变更记录ID及异议说明
     */
    public void rejectChange(ChangeLog entity) {
        schemaMonitorDao.rejectChange(entity);
    }

    /**
     * 撤销对变更记录的异议标记。
     *
     * <p>将之前标记为异议的变更记录恢复到正常状态。</p>
     *
     * @param entity 操作参数，需包含变更记录ID
     */
    public void cancelObjection(ChangeLog entity) {
        schemaMonitorDao.cancelObjection(entity);
    }

    // ========== 批量操作 ==========

    /**
     * 批量确认变更记录（事务内执行）。
     *
     * <p>一次性对多条变更记录执行确认操作，提高操作效率。</p>
     *
     * @param ids 需要确认的变更记录ID列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchConfirmChanges(List<Long> ids) {
        log.info("批量确认变更, ids={}", ids);
        schemaMonitorDao.batchConfirmChanges(ids);
    }

    /**
     * 批量标记异议（事务内执行）。
     *
     * <p>一次性对多条变更记录标记异议，附上统一的备注说明。</p>
     *
     * @param ids 需要标记异议的变更记录ID列表
     * @param remark 异议说明/备注信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchRejectChanges(List<Long> ids, String remark) {
        log.info("批量标记异议, ids={}, remark={}", ids, remark);
        schemaMonitorDao.batchRejectChanges(ids, remark);
    }

    /**
     * 获取订阅用户关注的表最近变更
     *
     * @param userId 用户ID
     * @param limit 最大返回条数
     * @return 变更日志列表
     */
    public List<ChangeLog> getChangesBySubscriber(String userId, int limit) {
        log.debug("获取订阅用户最近变更, userId={}, limit={}", userId, limit);

        List<DataSubscription> subs = dataSubscriptionDao.findBySubscriber(userId);
        if (subs == null || subs.isEmpty()) {
            return new ArrayList<>();
        }

        List<String> subscribedTables = new ArrayList<>(subs.size());
        for (DataSubscription sub : subs) {
            String tn = sub.getTableName();
            if (tn != null) subscribedTables.add(tn);
        }
        if (subscribedTables.isEmpty()) {
            return new ArrayList<>();
        }

        // 将过滤下推到 SQL 层：只查询订阅表范围内的变更，避免全量加载后内存过滤
        ChangeLog query = new ChangeLog();
        query.setDays(30);
        query.setSubscribedTables(subscribedTables);
        query.setLimit(limit);
        return schemaMonitorDao.getChangeLogsBySubscribedTables(query);
    }

    // ========== 合规审计报告 ==========

    /** 审计报告常量：统计周期 */
    private static final int AUDIT_DAYS_WEEK = 7;
    private static final int AUDIT_DAYS_MONTH = 30;
    private static final int AUDIT_DAYS_QUARTER = 90;

    /**
     * 【架构优化】获取合规审计报告（并行查询优化）。
     * 由 ReportController→SchemaMonitorDao 直调迁移至 Service 层。
     *
     * @param period 统计周期："QUARTER"=90天，"MONTH"=30天，其他=7天
     * @return 包含变更统计、质量统计、关系统计、表统计的报告数据
     */
    public Map<String, Object> getAuditReport(String period) {
        final int days = resolveAuditDays(period);
        final Map<String, Object> report = new HashMap<>();

        CompletableFuture<Integer> f1 = CompletableFuture.supplyAsync(
                () -> schemaMonitorDao.getChangeCount(days));
        CompletableFuture<Integer> f2 = CompletableFuture.supplyAsync(
                () -> schemaMonitorDao.getConfirmedChangeCount(days));
        CompletableFuture<Integer> f3 = CompletableFuture.supplyAsync(
                () -> schemaMonitorDao.getPendingChangeCount(days));
        CompletableFuture<Integer> f4 = CompletableFuture.supplyAsync(
                () -> schemaMonitorDao.getOpenIssueCount());
        CompletableFuture<Integer> f5 = CompletableFuture.supplyAsync(
                () -> schemaMonitorDao.getFixedIssueCount(days));
        CompletableFuture<Integer> f6 = CompletableFuture.supplyAsync(
                () -> schemaMonitorDao.getRelationCount());
        CompletableFuture<Integer> f7 = CompletableFuture.supplyAsync(
                () -> schemaMonitorDao.getApprovedRelationCount());
        CompletableFuture<Integer> f8 = CompletableFuture.supplyAsync(
                () -> schemaMonitorDao.getTableCount(null));
        CompletableFuture<Integer> f9 = CompletableFuture.supplyAsync(
                () -> schemaMonitorDao.getTablespaceCount(null));

        CompletableFuture.allOf(f1, f2, f3, f4, f5, f6, f7, f8, f9).join();

        try {
            report.put("changeCount", f1.get());
            report.put("confirmedCount", f2.get());
            report.put("pendingCount", f3.get());
            report.put("openIssues", f4.get());
            report.put("fixedIssues", f5.get());
            report.put("totalRelations", f6.get());
            report.put("approvedCount", f7.get());
            report.put("totalTables", f8.get());
            report.put("totalTablespaces", f9.get());
        } catch (InterruptedException | java.util.concurrent.ExecutionException e) {
            Thread.currentThread().interrupt();
            throw new DataGovernanceException("审计报告生成失败: " + e.getMessage());
        }

        return report;
    }

    /**
     * 同步治理日历事件（结构变更检测后）
     */
    private void syncGovernanceCalendar(String checkType, String scopeType, Map<String, Object> result) {
        try {
            int changesFound = result != null && result.get("changesFound") != null
                    ? ((Number) result.get("changesFound")).intValue() : 0;
            int checkedTables = result != null && result.get("checkedTables") != null
                    ? ((Number) result.get("checkedTables")).intValue() : 0;
            String scope = scopeType != null ? scopeType : "全量";
            StringBuilder desc = new StringBuilder();
            desc.append(checkType).append("，检查范围: ").append(scope);
            desc.append("，检查表 ").append(checkedTables).append(" 张");
            desc.append("，检测到结构变更 ").append(changesFound).append(" 条");
            governanceCalendarService.syncEvent(
                    GovernanceCalendarService.ET_STRUCTURE_CHANGE,
                    checkType + " - " + scope + "（" + changesFound + " 条变更）",
                    desc.toString(),
                    new Date(),
                    null,
                    "SYSTEM",
                    changesFound > 0 ? GovernanceCalendarService.ST_PENDING : GovernanceCalendarService.ST_COMPLETED,
                    null,
                    GovernanceCalendarService.SM_METADATA,
                    System.currentTimeMillis());
        } catch (Exception ex) {
            log.warn("结构变更检测后同步治理日历失败: {}", ex.getMessage());
        }
    }

    private int resolveAuditDays(String period) {
        if ("QUARTER".equals(period)) return AUDIT_DAYS_QUARTER;
        if ("MONTH".equals(period)) return AUDIT_DAYS_MONTH;
        return AUDIT_DAYS_WEEK;
    }
}