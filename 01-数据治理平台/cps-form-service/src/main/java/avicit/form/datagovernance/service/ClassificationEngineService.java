package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.ClassificationRuleDao;
import avicit.form.datagovernance.dao.ClassificationScanTaskDao;
import avicit.form.datagovernance.dao.ClassificationScanResultDao;
import avicit.form.datagovernance.dao.ClassificationAuditLogDao;
import avicit.form.datagovernance.dao.QualityCheckDao;
import avicit.form.datagovernance.entity.AllColumnsInfo;
import avicit.form.datagovernance.entity.ClassificationAuditLog;
import avicit.form.datagovernance.entity.ClassificationRule;
import avicit.form.datagovernance.entity.ClassificationScanResult;
import avicit.form.datagovernance.entity.ClassificationScanTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 分类分级规则引擎 ─ 核心匹配与扫描逻辑
 *
 * <p>功能：</p>
 * <ul>
 *   <li>加载已启用的识别规则</li>
 *   <li>扫描数据库表/列，执行模式匹配</li>
 *   <li>生成扫描结果并关联分级、分类</li>
 *   <li>同步写回 DG_TABLE_BUSINESS_META / COLUMN_BUSINESS_META（审计日志）</li>
 *   <li>支持异步后台扫描 + 进度轮询</li>
 * </ul>
 *
 * <p>匹配模式 (matchMode)：</p>
 * <ul>
 *   <li>CONTAINS_ANY: 列名包含 patterns 中任一模式（默认）</li>
 *   <li>EXACT: 列名精确匹配</li>
 *   <li>STARTS_WITH: 列名以任一模式开头</li>
 *   <li>ENDS_WITH: 列名以任一模式结尾</li>
 *   <li>REGEX: 使用正则表达式匹配</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since V3.3.0
 */
@Service
@DS("lcqd")
public class ClassificationEngineService {

    private static final Logger log = LoggerFactory.getLogger(ClassificationEngineService.class);

    @Autowired
    private ClassificationRuleDao ruleDao;

    @Autowired
    private ClassificationScanTaskDao scanTaskDao;

    @Autowired
    private ClassificationScanResultDao scanResultDao;

    @Autowired
    private ClassificationAuditLogDao auditLogDao;

    @Autowired
    private QualityCheckDao qualityCheckDao;

    @Autowired
    private GovernanceCalendarService governanceCalendarService;

    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    // ========== 通用工具方法 ==========

    /**
     * 提取规则的 patterns 列表（从 ruleConfig JSON 中解析）
     */
    @SuppressWarnings("unchecked")
    public List<String> extractPatterns(String ruleConfig) {
        List<String> patterns = new ArrayList<>();
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            Map<String, Object> config = mapper.readValue(ruleConfig, Map.class);
            Object patternsObj = config.get("patterns");
            if (patternsObj instanceof List) {
                for (Object p : (List<?>) patternsObj) {
                    patterns.add(String.valueOf(p));
                }
            }
        } catch (Exception e) {
            // JSON 解析失败，返回空列表
        }
        return patterns;
    }

    /**
     * 提取规则的 matchMode
     */
    public String extractMatchMode(String ruleConfig) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            Map<String, Object> config = mapper.readValue(ruleConfig, Map.class);
            Object mode = config.get("matchMode");
            return mode != null ? mode.toString() : "CONTAINS_ANY";
        } catch (Exception e) {
            return "CONTAINS_ANY";
        }
    }

    /**
     * 提取规则的 caseSensitive 标志
     */
    public boolean extractCaseSensitive(String ruleConfig) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            Map<String, Object> config = mapper.readValue(ruleConfig, Map.class);
            Object cs = config.get("caseSensitive");
            return cs instanceof Boolean ? (Boolean) cs : false;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 判断列名是否匹配规则
     *
     * @param columnName  列名
     * @param pattern     匹配模式（含通配符 *）
     * @param matchMode   匹配方式
     * @param caseSensitive 是否大小写敏感
     * @return 是否匹配
     */
    public boolean matchesPattern(String columnName, String pattern, String matchMode, boolean caseSensitive) {
        String col = caseSensitive ? columnName : columnName.toUpperCase();
        String pat = caseSensitive ? pattern : pattern.toUpperCase();

        // 将通配符 * 转换为正则 .*
        String regexPattern = pat.replaceAll("\\*", ".*");

        switch (matchMode) {
            case "EXACT":
                return col.equals(regexPattern);
            case "STARTS_WITH":
                return col.matches("^" + regexPattern + ".*");
            case "ENDS_WITH":
                return col.matches(".*" + regexPattern + "$");
            case "REGEX":
                try {
                    return col.matches(pat);
                } catch (Exception e) {
                    return false;
                }
            case "CONTAINS_ANY":
            default:
                return col.matches(".*" + regexPattern + ".*");
        }
    }

    // ========== 规则加载 ==========

    /**
     * 加载所有已启用的规则
     */
    public List<ClassificationRule> loadEnabledRules() {
        return ruleDao.findAllEnabled();
    }

    // ========== 异步扫描 ==========

    /**
     * 异步执行分类分级扫描任务
     *
     * <p>执行流程：</p>
     * <ol>
     *   <li>标记任务为 RUNNING</li>
     *   <li>加载已启用规则</li>
     *   <li>查询全库表/列（按表空间）</li>
     *   <li>逐列匹配规则，收集匹配结果</li>
     *   <li>批量写入扫描结果</li>
     *   <li>更新任务状态为 COMPLETED/FAILED</li>
     * </ol>
     *
     * @param taskId 扫描任务ID
     */
    @Async
    public void executeScan(Long taskId) {
        ClassificationScanTask task = scanTaskDao.findById(taskId);
        if (task == null) {
            return;
        }

        try {
            scanTaskDao.updateStatus(taskId, "RUNNING");

            List<ClassificationRule> rules = loadEnabledRules();
            if (rules.isEmpty()) {
                scanTaskDao.updateCompleted(taskId, "COMPLETED", 0, 0, DATE_FMT.format(new Date()));
                return;
            }

            List<AllColumnsInfo> allColumns = queryColumnsByScope(task);

            // 应用表名过滤器（支持通配符，如 T_EMP_%）
            if (task.getTableFilter() != null && !task.getTableFilter().trim().isEmpty()) {
                String filterPattern = task.getTableFilter().trim().toUpperCase().replace("%", ".*").replace("_", ".");
                allColumns.removeIf(col -> !col.getTableName().toUpperCase().matches(filterPattern));
            }

            // 统计总表数并更新任务
            Set<String> tableNames = new HashSet<>();
            for (AllColumnsInfo col : allColumns) {
                tableNames.add(col.getTableName());
            }
            scanTaskDao.updateTotalTables(taskId, tableNames.size());

            List<ClassificationScanResult> allResults = new ArrayList<>();
            Set<String> scannedTableSet = new HashSet<>();
            int matchedColumns = 0;

            for (AllColumnsInfo col : allColumns) {
                scannedTableSet.add(col.getTableName());
                matchedColumns += matchColumnAgainstRules(col, rules, taskId, allResults);
            }

            if (!allResults.isEmpty()) {
                scanResultDao.batchInsert(allResults);
            }

            scanTaskDao.updateCompleted(taskId, "COMPLETED", scannedTableSet.size(), matchedColumns, DATE_FMT.format(new Date()));

            // 自动同步治理日历事件
            try {
                String scope = task.getScanScope() != null ? task.getScanScope() : "ALL_TABLES";
                String desc = "扫描范围: " + scope;
                if (task.getTablespaceName() != null && !task.getTablespaceName().isEmpty()) {
                    desc += " (" + task.getTablespaceName() + ")";
                }
                desc += "，扫描表 " + scannedTableSet.size() + " 张，匹配命中 " + matchedColumns + " 列";
                governanceCalendarService.syncEvent(
                        GovernanceCalendarService.ET_CLASSIFICATION_SCAN,
                        "分类分级扫描完成 - " + scope,
                        desc,
                        new Date(),
                        null,
                        "SYSTEM",
                        GovernanceCalendarService.ST_COMPLETED,
                        null,
                        GovernanceCalendarService.SM_CLASSIFICATION,
                        taskId);
            } catch (Exception ex) {
                log.warn("分类分级扫描完成后同步治理日历失败: {}", ex.getMessage());
            }

        } catch (Exception e) {
            scanTaskDao.updateError(taskId, e.getMessage(), DATE_FMT.format(new Date()));
        }
    }

    /**
     * 对单列按优先级匹配规则，命中则生成扫描结果。
     * @return 匹配命中数（0 或 1）
     */
    private int matchColumnAgainstRules(AllColumnsInfo col, List<ClassificationRule> rules,
            Long taskId, List<ClassificationScanResult> allResults) {
        for (ClassificationRule rule : rules) {
            if (!"COLUMN".equals(rule.getScopeType())) {
                continue;
            }
            List<String> patterns = extractPatterns(rule.getRuleConfig());
            String matchMode = extractMatchMode(rule.getRuleConfig());
            boolean caseSensitive = extractCaseSensitive(rule.getRuleConfig());

            for (String pattern : patterns) {
                if (matchesPattern(col.getColumnName(), pattern, matchMode, caseSensitive)) {
                    ClassificationScanResult result = new ClassificationScanResult();
                    result.setTaskId(taskId);
                    result.setRuleId(rule.getId());
                    result.setTableName(col.getTableName());
                    result.setColumnName(col.getColumnName());
                    result.setScopeType("COLUMN");
                    result.setMatchedGrade(rule.getTargetGradeCode());
                    result.setMatchedCategoryId(rule.getTargetCategoryId());
                    result.setMatchReason("匹配规则 [" + rule.getRuleName() + "]：列名 [" + col.getColumnName() + "] 命中模式 [" + pattern + "]");
                    result.setConfirmStatus("PENDING");
                    allResults.add(result);
                    return 1;
                }
            }
        }
        return 0;
    }

    /**
     * 按扫描范围查询表/列数据
     */
    private List<AllColumnsInfo> queryColumnsByScope(ClassificationScanTask task) {
        List<AllColumnsInfo> result = new ArrayList<>();
        String scope = task.getScanScope() != null ? task.getScanScope() : "ALL_TABLES";

        if ("BY_TABLESPACE".equals(scope) && task.getTablespaceName() != null) {
            // 按指定表空间
            result.addAll(qualityCheckDao.getAllColumnsWithTableInfo(task.getTablespaceName()));
        } else {
            // ALL_TABLES 或自定义：获取所有表空间
            List<String> tablespaces = qualityCheckDao.getTablespaces();
            for (String ts : tablespaces) {
                try {
                    result.addAll(qualityCheckDao.getAllColumnsWithTableInfo(ts));
                } catch (Exception e) {
                    // 跳过无权限或异常的表空间
                }
            }
        }

        return result;
    }

    // ========== 审计日志 ==========

    /**
     * 记录分级变更审计日志
     */
    public void logGradeChange(String targetType, Long targetId, String tableName,
                               String columnName, String oldGrade, String newGrade,
                               String changeReason, String operator) {
        ClassificationAuditLog log = new ClassificationAuditLog();
        log.setOperationType(oldGrade == null ? "ASSIGN_GRADE" : "CHANGE_GRADE");
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setTableName(tableName);
        log.setColumnName(columnName);
        log.setOldGrade(oldGrade);
        log.setNewGrade(newGrade);
        log.setChangeReason(changeReason);
        log.setOperator(operator != null ? operator : "SYSTEM");
        auditLogDao.insert(log);
    }

    /**
     * 记录分类变更审计日志
     */
    public void logCategoryChange(String targetType, Long targetId, String tableName,
                                  String columnName, Long oldCategoryId, Long newCategoryId,
                                  String changeReason, String operator) {
        ClassificationAuditLog log = new ClassificationAuditLog();
        log.setOperationType(oldCategoryId == null ? "ASSIGN_CATEGORY" : "CHANGE_CATEGORY");
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setTableName(tableName);
        log.setColumnName(columnName);
        log.setOldCategoryId(oldCategoryId);
        log.setNewCategoryId(newCategoryId);
        log.setChangeReason(changeReason);
        log.setOperator(operator != null ? operator : "SYSTEM");
        auditLogDao.insert(log);
    }

    /**
     * 记录扫描确认审计日志
     */
    public void logScanConfirm(ClassificationScanResult result, String operator) {
        ClassificationAuditLog log = new ClassificationAuditLog();
        log.setOperationType("SCAN_CONFIRM");
        log.setTargetType(result.getScopeType());
        log.setTargetId(result.getId());
        log.setTableName(result.getTableName());
        log.setColumnName(result.getColumnName());
        log.setOldGrade(result.getMatchedGrade());
        log.setNewGrade(result.getConfirmedGrade());
        log.setChangeReason("扫描结果确认 " + result.getConfirmStatus());
        log.setOperator(operator != null ? operator : "SYSTEM");
        auditLogDao.insert(log);
    }
}
