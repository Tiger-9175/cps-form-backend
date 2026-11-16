package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.TableBusinessMetaDao;
import avicit.form.datagovernance.dao.WarehouseFlowRuleDao;
import avicit.form.datagovernance.entity.WarehouseFlowRule;
import avicit.form.datagovernance.entity.TableBusinessMeta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 数仓分层流向校验引擎
 *
 * <p>基于 SQL 静态解析，提取 INSERT INTO ... SELECT 语句中的源表和目标表，
 * 查表元数据获取 layerType，比对流向规则白名单，判断 ETL 流向是否合法。</p>
 *
 * <p>校验结果：
 * <ul>
 *   <li>ALLOW — 允许，流向合法</li>
 *   <li>REVIEW — 需评审，跨层引用需架构师审批</li>
 *   <li>DENY — 禁止，逆向依赖或同层互引，直接阻断</li>
 *   <li>UNKNOWN — 未知，未配置规则或表分层未设置</li>
 * </ul></p>
 */
@Service
@DS("lcqd")
public class WarehouseFlowValidateService {

    private static final Logger log = LoggerFactory.getLogger(WarehouseFlowValidateService.class);

    @Autowired
    private WarehouseFlowRuleDao warehouseFlowRuleDao;

    @Autowired
    private TableBusinessMetaDao tableBusinessMetaDao;

    /**
     * SQL 中提取 INSERT INTO 目标表的正则
     * 匹配：INSERT INTO table_name / INSERT OVERWRITE TABLE table_name
     */
    private static final Pattern INSERT_TARGET_PATTERN = Pattern.compile(
            "INSERT\\s+(?:INTO|OVERWRITE\\s+TABLE)\\s+(\\w+)",
            Pattern.CASE_INSENSITIVE
    );

    /**
     * SQL 中提取 FROM 和 JOIN 源表的正则
     * 匹配：FROM table_name / JOIN table_name
     */
    private static final Pattern SOURCE_TABLE_PATTERN = Pattern.compile(
            "(?:FROM|JOIN)\\s+(\\w+)",
            Pattern.CASE_INSENSITIVE
    );

    /**
     * 校验 SQL 的分层流向是否合法
     *
     * @param sql 待校验的 SQL 语句
     * @return 校验结果
     */
    public FlowValidationResult validateSql(String sql) {
        log.info("校验SQL流向, sql长度={}", sql == null ? 0 : sql.length());

        FlowValidationResult result = new FlowValidationResult();
        result.setSql(sql);

        if (sql == null || sql.trim().isEmpty()) {
            result.setOverallStatus("INVALID");
            result.setSummary("SQL为空，无法校验");
            return result;
        }

        // 1. 提取目标表
        List<String> targetTables = extractTables(sql, INSERT_TARGET_PATTERN);
        result.setTargetTables(targetTables);

        // 2. 提取源表
        List<String> sourceTables = extractTables(sql, SOURCE_TABLE_PATTERN);
        // 排除目标表本身（避免 INSERT INTO t SELECT * FROM t 误判）
        sourceTables.removeAll(targetTables);
        result.setSourceTables(sourceTables);

        if (targetTables.isEmpty()) {
            result.setOverallStatus("SKIP");
            result.setSummary("未检测到 INSERT 语句，跳过流向校验");
            return result;
        }

        if (sourceTables.isEmpty()) {
            result.setOverallStatus("SKIP");
            result.setSummary("未检测到源表，跳过流向校验");
            return result;
        }

        // 3. 逐对校验流向
        boolean hasDeny = false;
        boolean hasReview = false;
        List<FlowValidationResult.FlowCheck> checks = new ArrayList<>();

        for (String targetTable : targetTables) {
            String targetLayer = getLayerTypeByTableName(targetTable);

            for (String sourceTable : sourceTables) {
                String sourceLayer = getLayerTypeByTableName(sourceTable);

                FlowValidationResult.FlowCheck check = new FlowValidationResult.FlowCheck();
                check.setSourceTable(sourceTable);
                check.setSourceLayer(sourceLayer);
                check.setTargetTable(targetTable);
                check.setTargetLayer(targetLayer);

                // 同层互引校验
                if (sourceLayer != null && sourceLayer.equals(targetLayer)) {
                    check.setStatus("DENY");
                    check.setMessage("禁止同层互引：" + sourceLayer + " → " + targetLayer);
                    hasDeny = true;
                    checks.add(check);
                    continue;
                }

                // 查流向规则
                if (sourceLayer == null || targetLayer == null) {
                    check.setStatus("UNKNOWN");
                    check.setMessage("表分层未设置，无法校验流向");
                    checks.add(check);
                    continue;
                }

                WarehouseFlowRule rule = warehouseFlowRuleDao.findByLayers(sourceLayer, targetLayer);
                if (rule == null) {
                    check.setStatus("UNKNOWN");
                    check.setMessage("未配置流向规则：" + sourceLayer + " → " + targetLayer);
                } else {
                    check.setStatus(rule.getRuleType());
                    switch (rule.getRuleType()) {
                        case "ALLOW":
                            check.setMessage("流向合法：" + sourceLayer + " → " + targetLayer);
                            break;
                        case "REVIEW":
                            check.setMessage("跨层引用需评审：" + sourceLayer + " → " + targetLayer);
                            hasReview = true;
                            break;
                        case "DENY":
                            check.setMessage("禁止逆向依赖：" + sourceLayer + " → " + targetLayer);
                            hasDeny = true;
                            break;
                        default:
                            check.setStatus("UNKNOWN");
                            check.setMessage("未知规则类型：" + rule.getRuleType());
                    }
                }
                checks.add(check);
            }
        }

        result.setChecks(checks);

        // 4. 汇总结果
        if (hasDeny) {
            result.setOverallStatus("DENY");
            result.setSummary("校验不通过：存在禁止的逆向依赖或同层互引");
        } else if (hasReview) {
            result.setOverallStatus("REVIEW");
            result.setSummary("需评审：存在跨层引用，需架构师审批");
        } else {
            result.setOverallStatus("ALLOW");
            result.setSummary("校验通过：所有流向均合法");
        }

        return result;
    }

    /**
     * 获取所有流向规则
     */
    public List<WarehouseFlowRule> getAllFlowRules() {
        return warehouseFlowRuleDao.findAll();
    }

    /**
     * 按ID获取流向规则
     */
    public WarehouseFlowRule getFlowRuleById(Long id) {
        return warehouseFlowRuleDao.findById(id);
    }

    /**
     * 新增流向规则
     */
    public void createFlowRule(WarehouseFlowRule rule) {
        log.info("新增流向规则, {} → {}", rule.getSourceLayer(), rule.getTargetLayer());
        WarehouseFlowRule existing = warehouseFlowRuleDao.findByLayers(
                rule.getSourceLayer(), rule.getTargetLayer());
        if (existing != null) {
            throw new IllegalArgumentException("流向规则已存在：" +
                    rule.getSourceLayer() + " → " + rule.getTargetLayer());
        }
        if (rule.getEnabled() == null) {
            rule.setEnabled(1);
        }
        warehouseFlowRuleDao.insert(rule);
    }

    /**
     * 更新流向规则
     */
    public void updateFlowRule(WarehouseFlowRule rule) {
        log.info("更新流向规则, id={}", rule.getId());
        warehouseFlowRuleDao.update(rule);
    }

    /**
     * 删除流向规则
     */
    public void deleteFlowRule(Long id) {
        log.info("删除流向规则, id={}", id);
        warehouseFlowRuleDao.delete(id);
    }

    /**
     * 直接按表名校验两表之间的分层流向是否合规
     *
     * <p>用于血缘关系新增时的流向预检：parentTable（源/上游）→ childTable（目标/下游）。
     * 查两表的 layerType，比对流向规则白名单，判断流向是否合法。</p>
     *
     * <p>校验结果：
     * <ul>
     *   <li>ALLOW — 允许，流向合法</li>
     *   <li>REVIEW — 需评审，跨层引用需架构师审批</li>
     *   <li>DENY — 禁止，逆向依赖或同层互引</li>
     *   <li>UNKNOWN — 未知，表分层未设置或未配置规则</li>
     *   <li>SKIP — 跳过，表名为空</li>
     * </ul></p>
     *
     * @param sourceTable 源表名（上游/parent）
     * @param targetTable 目标表名（下游/child）
     * @return 校验结果
     */
    public FlowValidationResult validateFlowByTables(String sourceTable, String targetTable) {
        log.info("校验表对流向, sourceTable={}, targetTable={}", sourceTable, targetTable);

        FlowValidationResult result = new FlowValidationResult();
        result.setSql(null);

        if (sourceTable == null || sourceTable.trim().isEmpty()
                || targetTable == null || targetTable.trim().isEmpty()) {
            result.setOverallStatus("SKIP");
            result.setSummary("表名为空，跳过流向校验");
            result.setChecks(new ArrayList<>());
            return result;
        }

        sourceTable = sourceTable.toUpperCase();
        targetTable = targetTable.toUpperCase();

        List<String> sourceTables = new ArrayList<>();
        sourceTables.add(sourceTable);
        List<String> targetTables = new ArrayList<>();
        targetTables.add(targetTable);
        result.setSourceTables(sourceTables);
        result.setTargetTables(targetTables);

        String sourceLayer = getLayerTypeByTableName(sourceTable);
        String targetLayer = getLayerTypeByTableName(targetTable);

        FlowValidationResult.FlowCheck check = new FlowValidationResult.FlowCheck();
        check.setSourceTable(sourceTable);
        check.setSourceLayer(sourceLayer);
        check.setTargetTable(targetTable);
        check.setTargetLayer(targetLayer);

        // 同层互引校验
        if (sourceLayer != null && sourceLayer.equals(targetLayer)) {
            check.setStatus("DENY");
            check.setMessage("禁止同层互引：" + sourceLayer + " → " + targetLayer);
            result.setOverallStatus("DENY");
            result.setSummary("校验不通过：禁止同层互引（" + sourceLayer + " → " + targetLayer + "）");
            List<FlowValidationResult.FlowCheck> checks = new ArrayList<>();
            checks.add(check);
            result.setChecks(checks);
            return result;
        }

        // 分层未设置
        if (sourceLayer == null || targetLayer == null) {
            check.setStatus("UNKNOWN");
            check.setMessage("表分层未设置，无法校验流向");
            result.setOverallStatus("UNKNOWN");
            result.setSummary("表分层未设置（源表：" + (sourceLayer == null ? "未配置" : sourceLayer)
                    + "，目标表：" + (targetLayer == null ? "未配置" : targetLayer) + "），无法校验流向");
            List<FlowValidationResult.FlowCheck> checks = new ArrayList<>();
            checks.add(check);
            result.setChecks(checks);
            return result;
        }

        // 查流向规则
        WarehouseFlowRule rule = warehouseFlowRuleDao.findByLayers(sourceLayer, targetLayer);
        if (rule == null) {
            check.setStatus("UNKNOWN");
            check.setMessage("未配置流向规则：" + sourceLayer + " → " + targetLayer);
            result.setOverallStatus("UNKNOWN");
            result.setSummary("未配置流向规则：" + sourceLayer + " → " + targetLayer);
        } else {
            check.setStatus(rule.getRuleType());
            switch (rule.getRuleType()) {
                case "ALLOW":
                    check.setMessage("流向合法：" + sourceLayer + " → " + targetLayer);
                    result.setOverallStatus("ALLOW");
                    result.setSummary("校验通过：流向合法（" + sourceLayer + " → " + targetLayer + "）");
                    break;
                case "REVIEW":
                    check.setMessage("跨层引用需评审：" + sourceLayer + " → " + targetLayer);
                    result.setOverallStatus("REVIEW");
                    result.setSummary("需评审：跨层引用（" + sourceLayer + " → " + targetLayer + "），需架构师审批");
                    break;
                case "DENY":
                    check.setMessage("禁止逆向依赖：" + sourceLayer + " → " + targetLayer);
                    result.setOverallStatus("DENY");
                    result.setSummary("校验不通过：禁止逆向依赖（" + sourceLayer + " → " + targetLayer + "）");
                    break;
                default:
                    check.setStatus("UNKNOWN");
                    check.setMessage("未知规则类型：" + rule.getRuleType());
                    result.setOverallStatus("UNKNOWN");
                    result.setSummary("未知规则类型：" + rule.getRuleType());
            }
        }

        List<FlowValidationResult.FlowCheck> checks = new ArrayList<>();
        checks.add(check);
        result.setChecks(checks);
        return result;
    }

    // ====== 内部方法 ======

    /**
     * 从 SQL 中提取表名
     */
    private List<String> extractTables(String sql, Pattern pattern) {
        List<String> tables = new ArrayList<>();
        Matcher matcher = pattern.matcher(sql);
        while (matcher.find()) {
            String table = matcher.group(1).toUpperCase();
            if (!tables.contains(table)) {
                tables.add(table);
            }
        }
        return tables;
    }

    /**
     * 通过表名查表元数据获取 layerType
     */
    private String getLayerTypeByTableName(String tableName) {
        try {
            TableBusinessMeta meta = tableBusinessMetaDao.findByTableName(tableName);
            if (meta != null) {
                return meta.getLayerType();
            }
        } catch (Exception e) {
            log.warn("查询表元数据失败, tableName={}", tableName);
        }
        return null;
    }

    /**
     * 流向校验结果对象
     */
    public static class FlowValidationResult {
        private String sql;
        private List<String> sourceTables;
        private List<String> targetTables;
        private String overallStatus;
        private String summary;
        private List<FlowCheck> checks;

        public String getSql() { return sql; }
        public void setSql(String sql) { this.sql = sql; }

        public List<String> getSourceTables() { return sourceTables; }
        public void setSourceTables(List<String> sourceTables) { this.sourceTables = sourceTables; }

        public List<String> getTargetTables() { return targetTables; }
        public void setTargetTables(List<String> targetTables) { this.targetTables = targetTables; }

        public String getOverallStatus() { return overallStatus; }
        public void setOverallStatus(String overallStatus) { this.overallStatus = overallStatus; }

        public String getSummary() { return summary; }
        public void setSummary(String summary) { this.summary = summary; }

        public List<FlowCheck> getChecks() { return checks; }
        public void setChecks(List<FlowCheck> checks) { this.checks = checks; }

        /**
         * 单条流向校验结果
         */
        public static class FlowCheck {
            private String sourceTable;
            private String sourceLayer;
            private String targetTable;
            private String targetLayer;
            private String status;
            private String message;

            public String getSourceTable() { return sourceTable; }
            public void setSourceTable(String sourceTable) { this.sourceTable = sourceTable; }

            public String getSourceLayer() { return sourceLayer; }
            public void setSourceLayer(String sourceLayer) { this.sourceLayer = sourceLayer; }

            public String getTargetTable() { return targetTable; }
            public void setTargetTable(String targetTable) { this.targetTable = targetTable; }

            public String getTargetLayer() { return targetLayer; }
            public void setTargetLayer(String targetLayer) { this.targetLayer = targetLayer; }

            public String getStatus() { return status; }
            public void setStatus(String status) { this.status = status; }

            public String getMessage() { return message; }
            public void setMessage(String message) { this.message = message; }
        }
    }
}
