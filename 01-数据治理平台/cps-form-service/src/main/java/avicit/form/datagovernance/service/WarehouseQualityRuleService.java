package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.dao.TableBusinessMetaDao;
import avicit.form.datagovernance.dao.WarehouseQualityRuleDao;
import avicit.form.datagovernance.entity.WarehouseQualityRule;
import avicit.form.datagovernance.entity.TableBusinessMeta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 数仓分层质量门禁引擎
 *
 * <p>按分层（ODS/DWD/DWS/DIM/ADS）配置质量校验规则，执行质量门禁检查。
 * 强规则(STRONG)不通过时阻断下游调度，弱规则(WEAK)仅告警通知。</p>
 *
 * <p>校验执行流程：
 * <ol>
 *   <li>根据表名查询 DG_TABLE_BUSINESS_META 获取 layerType</li>
 *   <li>查询该分层所有启用的质量规则</li>
 *   <li>将规则 SQL 中的 ${TABLE_NAME} 占位符替换为实际表名</li>
 *   <li>通过 JdbcTemplate 执行 SQL 获取数值型结果</li>
 *   <li>按运算符(GT/GE/LT/LE/EQ/NE)与阈值比较，满足条件即为不通过</li>
 *   <li>汇总结果：任一强规则不通过 → 阻断；仅弱规则不通过 → 告警</li>
 * </ol></p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
@Service
@DS("lcqd")
/**
 * 数仓分层「质量门禁规则」服务（读写 DG_WAREHOUSE_QUALITY_RULE）。
 *
 * @deprecated 2026-11-13 标记。原因：
 *   <ul>
 *     <li>该表数据与 {@code DG_QUALITY_CHECK_RULE} 是同一批规则的拷贝（各 11 条）；</li>
 *     <li>前端「数仓规则」页实际调用的是 {@code GET /quality/rules}（读 DG_QUALITY_CHECK_RULE），
 *         全前端无任何位置调用 {@code /warehouse/quality-rules}；</li>
 *     <li>保留仅为兼容可能存在的外部脚本/接口调用方，计划下个版本删除。</li>
 *   </ul>
 *   <b>不要在新功能中使用本服务</b>，请改用 {@link QualityRuleService}。
 */
@Deprecated
public class WarehouseQualityRuleService {

    private static final Logger log = LoggerFactory.getLogger(WarehouseQualityRuleService.class);

    /** 规则SQL中表名占位符 */
    private static final String TABLE_NAME_PLACEHOLDER = "${TABLE_NAME}";

    @Autowired
    private WarehouseQualityRuleDao warehouseQualityRuleDao;

    @Autowired
    private TableBusinessMetaDao tableBusinessMetaDao;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ====== 规则管理 CRUD ======

    /**
     * 获取所有质量规则
     */
    public List<WarehouseQualityRule> getAllRules() {
        log.debug("获取所有质量门禁规则");
        return warehouseQualityRuleDao.findAll();
    }

    /**
     * 按分层获取启用的质量规则
     */
    public List<WarehouseQualityRule> getRulesByLayer(String layerCode) {
        log.debug("按分层获取质量规则, layerCode={}", layerCode);
        return warehouseQualityRuleDao.findEnabledByLayer(layerCode);
    }

    /**
     * 按ID获取规则
     */
    public WarehouseQualityRule getRuleById(Long id) {
        return warehouseQualityRuleDao.findById(id);
    }

    /**
     * 新增质量规则
     */
    public void createRule(WarehouseQualityRule rule) {
        log.info("新增质量门禁规则, ruleName={}, layerCode={}", rule.getRuleName(), rule.getLayerCode());
        if (rule.getEnabled() == null) {
            rule.setEnabled(1);
        }
        if (rule.getRuleOperator() == null || rule.getRuleOperator().isEmpty()) {
            rule.setRuleOperator("GT");
        }
        warehouseQualityRuleDao.insert(rule);
    }

    /**
     * 更新质量规则
     */
    public void updateRule(WarehouseQualityRule rule) {
        log.info("更新质量门禁规则, id={}", rule.getId());
        if (rule.getId() == null) {
            throw new IllegalArgumentException("更新质量规则时ID不能为空");
        }
        warehouseQualityRuleDao.update(rule);
    }

    /**
     * 删除质量规则
     */
    public void deleteRule(Long id) {
        log.info("删除质量门禁规则, id={}", id);
        warehouseQualityRuleDao.delete(id);
    }

    // ====== 质量门禁执行 ======

    /**
     * 对指定表执行质量门禁检查
     *
     * <p>根据表的 layerType 查找对应分层的质量规则，逐条执行 SQL 校验，
     * 汇总强规则/弱规则的通过情况。</p>
     *
     * @param tableName 待校验表名
     * @return 门禁检查结果
     */
    public QualityCheckResult executeCheck(String tableName) {
        log.info("执行质量门禁检查, tableName={}", tableName);

        QualityCheckResult result = new QualityCheckResult();
        result.setTableName(tableName);

        // 1. 查表元数据获取分层
        TableBusinessMeta meta = tableBusinessMetaDao.findByTableName(tableName);
        if (meta == null || meta.getLayerType() == null || meta.getLayerType().isEmpty()) {
            result.setOverallStatus("SKIP");
            result.setSummary("表 [" + tableName + "] 未配置数仓分层，跳过质量门禁");
            result.setChecks(new ArrayList<>());
            return result;
        }

        String layerCode = meta.getLayerType();
        result.setLayerCode(layerCode);

        // 2. 查询该分层启用的质量规则
        List<WarehouseQualityRule> rules = warehouseQualityRuleDao.findEnabledByLayer(layerCode);
        if (rules == null || rules.isEmpty()) {
            result.setOverallStatus("SKIP");
            result.setSummary("分层 [" + layerCode + "] 未配置质量规则，跳过门禁检查");
            result.setChecks(new ArrayList<>());
            return result;
        }

        // 3. 逐条执行规则
        boolean hasStrongFail = false;
        boolean hasWeakFail = false;
        List<QualityCheckResult.CheckDetail> checks = new ArrayList<>();

        for (WarehouseQualityRule rule : rules) {
            QualityCheckResult.CheckDetail detail = new QualityCheckResult.CheckDetail();
            detail.setRuleId(rule.getId());
            detail.setRuleName(rule.getRuleName());
            detail.setLayerCode(rule.getLayerCode());
            detail.setRuleDimension(rule.getRuleDimension());
            detail.setRuleSeverity(rule.getRuleSeverity());
            detail.setOperator(rule.getRuleOperator());
            detail.setThreshold(rule.getRuleThreshold());

            // 替换占位符并执行SQL
            String sql = rule.getRuleSql();
            if (sql == null || sql.trim().isEmpty()) {
                detail.setStatus("SKIP");
                detail.setMessage("规则SQL为空，跳过");
                checks.add(detail);
                continue;
            }

            String executedSql = sql.replace(TABLE_NAME_PLACEHOLDER, tableName);
            detail.setExecutedSql(executedSql);

            try {
                // 执行SQL获取数值型结果
                Double actualValue = executeRuleSql(executedSql);
                detail.setActualValue(actualValue);

                // 比较阈值，满足条件即为不通过（检测到质量问题）
                boolean failed = compareThreshold(actualValue, rule.getRuleOperator(), rule.getRuleThreshold());
                if (failed) {
                    detail.setStatus("FAIL");
                    detail.setMessage("不通过：" + actualValue + " " + rule.getRuleOperator() + " " + rule.getRuleThreshold());
                    if ("STRONG".equalsIgnoreCase(rule.getRuleSeverity())) {
                        hasStrongFail = true;
                    } else {
                        hasWeakFail = true;
                    }
                } else {
                    detail.setStatus("PASS");
                    detail.setMessage("通过：" + actualValue + " 未触发 " + rule.getRuleOperator() + " " + rule.getRuleThreshold());
                }
            } catch (Exception e) {
                log.warn("执行质量规则SQL失败, ruleId={}, sql={}", rule.getId(), executedSql, e);
                detail.setStatus("ERROR");
                detail.setMessage("执行异常：" + e.getMessage());
                // SQL执行异常按强规则失败处理（安全优先）
                if ("STRONG".equalsIgnoreCase(rule.getRuleSeverity())) {
                    hasStrongFail = true;
                } else {
                    hasWeakFail = true;
                }
            }
            checks.add(detail);
        }

        result.setChecks(checks);

        // 4. 汇总结果
        if (hasStrongFail) {
            result.setOverallStatus("BLOCK");
            result.setSummary("门禁阻断：分层 [" + layerCode + "] 存在强规则不通过，已阻断下游调度");
        } else if (hasWeakFail) {
            result.setOverallStatus("WARN");
            result.setSummary("门禁告警：分层 [" + layerCode + "] 存在弱规则不通过，已通知Owner，任务继续");
        } else {
            result.setOverallStatus("PASS");
            result.setSummary("门禁通过：分层 [" + layerCode + "] 所有质量规则均通过");
        }

        return result;
    }

    // ====== 内部方法 ======

    /**
     * 执行规则SQL并返回数值型结果
     */
    private Double executeRuleSql(String sql) {
        // 只允许SELECT语句，防止DDL/DML注入
        String trimmed = sql.trim().toUpperCase();
        if (!trimmed.startsWith("SELECT")) {
            throw new IllegalArgumentException("质量规则SQL必须是SELECT语句");
        }
        Number num = jdbcTemplate.queryForObject(sql, Number.class);
        return num == null ? null : num.doubleValue();
    }

    /**
     * 比较实际值是否满足阈值条件（满足即为检测到质量问题，规则不通过）
     *
     * @param actual 实际值
     * @param operator 运算符 GT/GE/LT/LE/EQ/NE
     * @param thresholdStr 阈值字符串
     * @return true-满足条件(不通过)，false-不满足(通过)
     */
    private boolean compareThreshold(Double actual, String operator, String thresholdStr) {
        if (actual == null) {
            return false;
        }
        double threshold;
        try {
            threshold = Double.parseDouble(thresholdStr);
        } catch (NumberFormatException e) {
            log.warn("阈值格式错误, threshold={}", thresholdStr);
            return false;
        }

        switch (operator != null ? operator.toUpperCase() : "GT") {
            case "GT": return actual > threshold;
            case "GE": return actual >= threshold;
            case "LT": return actual < threshold;
            case "LE": return actual <= threshold;
            case "EQ": return Math.abs(actual - threshold) < 1e-9;
            case "NE": return Math.abs(actual - threshold) >= 1e-9;
            default: return actual > threshold;
        }
    }

    // ====== 结果对象 ======

    /**
     * 质量门禁检查结果
     */
    public static class QualityCheckResult {
        /** 表名 */
        private String tableName;
        /** 分层编码 */
        private String layerCode;
        /** 总体状态：PASS(通过)/WARN(告警)/BLOCK(阻断)/SKIP(跳过) */
        private String overallStatus;
        /** 汇总说明 */
        private String summary;
        /** 逐条规则检查明细 */
        private List<CheckDetail> checks;

        public String getTableName() { return tableName; }
        public void setTableName(String tableName) { this.tableName = tableName; }

        public String getLayerCode() { return layerCode; }
        public void setLayerCode(String layerCode) { this.layerCode = layerCode; }

        public String getOverallStatus() { return overallStatus; }
        public void setOverallStatus(String overallStatus) { this.overallStatus = overallStatus; }

        public String getSummary() { return summary; }
        public void setSummary(String summary) { this.summary = summary; }

        public List<CheckDetail> getChecks() { return checks; }
        public void setChecks(List<CheckDetail> checks) { this.checks = checks; }

        /**
         * 单条规则检查明细
         */
        public static class CheckDetail {
            private Long ruleId;
            private String ruleName;
            private String layerCode;
            private String ruleDimension;
            private String ruleSeverity;
            private String operator;
            private String threshold;
            private Double actualValue;
            /** 状态：PASS(通过)/FAIL(不通过)/SKIP(跳过)/ERROR(异常) */
            private String status;
            private String message;
            /** 实际执行的SQL（占位符已替换） */
            private String executedSql;

            public Long getRuleId() { return ruleId; }
            public void setRuleId(Long ruleId) { this.ruleId = ruleId; }

            public String getRuleName() { return ruleName; }
            public void setRuleName(String ruleName) { this.ruleName = ruleName; }

            public String getLayerCode() { return layerCode; }
            public void setLayerCode(String layerCode) { this.layerCode = layerCode; }

            public String getRuleDimension() { return ruleDimension; }
            public void setRuleDimension(String ruleDimension) { this.ruleDimension = ruleDimension; }

            public String getRuleSeverity() { return ruleSeverity; }
            public void setRuleSeverity(String ruleSeverity) { this.ruleSeverity = ruleSeverity; }

            public String getOperator() { return operator; }
            public void setOperator(String operator) { this.operator = operator; }

            public String getThreshold() { return threshold; }
            public void setThreshold(String threshold) { this.threshold = threshold; }

            public Double getActualValue() { return actualValue; }
            public void setActualValue(Double actualValue) { this.actualValue = actualValue; }

            public String getStatus() { return status; }
            public void setStatus(String status) { this.status = status; }

            public String getMessage() { return message; }
            public void setMessage(String message) { this.message = message; }

            public String getExecutedSql() { return executedSql; }
            public void setExecutedSql(String executedSql) { this.executedSql = executedSql; }
        }
    }
}
