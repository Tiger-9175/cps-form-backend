package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.dto.SystemConfigUpdateRequest;
import avicit.form.datagovernance.dto.SystemEntriesUpdateRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统设置服务
 * 提供调度管理、系统配置、入口管理
 *
 * <p>数据来源为 SYSTEM_SCHEDULE / SYSTEM_CONFIG / SYSTEM_ENTRY 表
 * （V3.9.7 起替换原内存 MOCK_SCHEDULES / MOCK_CONFIGS / MOCK_ENTRIES），
 * 若表不存在则返回空列表。</p>
 *
 * @author datagovernance Team
 * @since V3.9.0
 */
@Service
@DS("lcqd")
public class SystemSettingsService {

    private static final Logger log = LoggerFactory.getLogger(SystemSettingsService.class);

    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;

    // ===== 定时任务真实执行入口（@Lazy 避免与任务服务形成循环依赖）=====
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private SchemaMonitorService schemaMonitorService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private ScheduledSamplingService scheduledSamplingService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private AlertRuleEngineService alertRuleEngineService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private avicit.form.datagovernance.scheduler.GovernanceScoreScheduler governanceScoreScheduler;

    /** 定时质量检查（P0-2 配套，2026-11-09） */
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private ScheduledQualityCheckService scheduledQualityCheckService;

    /** 定时资产同步（P0.6 配套，2026-11-13） */
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private ScheduledAssetSyncService scheduledAssetSyncService;

    // ========== 调度管理 ==========

    /**
     * 获取调度任务列表
     */
    public Map<String, Object> getSchedules() {
        log.info("获取调度任务列表");
        Map<String, Object> result = new HashMap<>();
        if (jdbcTemplate == null) {
            result.put("list", new ArrayList<>());
            result.put("total", 0);
            return result;
        }
        try {
            List<Map<String, Object>> list = jdbcTemplate.queryForList(
                    "SELECT JOB_NAME AS \"jobName\", JOB_TITLE AS \"jobTitle\", "
                    + "DESCRIPTION AS \"description\", "
                    + "CASE WHEN ENABLED = 1 THEN 1 ELSE 0 END AS \"enabled\", "
                    + "TO_CHAR(LAST_RUN_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"lastRunTime\", "
                    + "TO_CHAR(NEXT_RUN_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"nextRunTime\" "
                    + "FROM SYSTEM_SCHEDULE ORDER BY JOB_NAME");
            result.put("list", list);
            result.put("total", list.size());
        } catch (Exception e) {
            log.warn("查询调度任务失败（表 SYSTEM_SCHEDULE 可能不存在）: {}", e.getMessage());
            result.put("list", new ArrayList<>());
            result.put("total", 0);
        }
        return result;
    }

    /**
     * 启停调度
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> updateSchedule(String jobName, boolean enabled) {
        log.info("更新调度: jobName={}, enabled={}", jobName, enabled);
        if (jdbcTemplate == null) {
            return null;
        }
        try {
            if (enabled) {
                jdbcTemplate.update(
                        "UPDATE SYSTEM_SCHEDULE SET ENABLED = 1, NEXT_RUN_TIME = SYSDATE + 1 WHERE JOB_NAME = ?",
                        jobName);
            } else {
                jdbcTemplate.update(
                        "UPDATE SYSTEM_SCHEDULE SET ENABLED = 0, NEXT_RUN_TIME = NULL WHERE JOB_NAME = ?",
                        jobName);
            }
            List<Map<String, Object>> list = jdbcTemplate.queryForList(
                    "SELECT JOB_NAME AS \"jobName\", JOB_TITLE AS \"jobTitle\", "
                    + "DESCRIPTION AS \"description\", "
                    + "CASE WHEN ENABLED = 1 THEN 1 ELSE 0 END AS \"enabled\", "
                    + "TO_CHAR(LAST_RUN_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"lastRunTime\", "
                    + "TO_CHAR(NEXT_RUN_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"nextRunTime\" "
                    + "FROM SYSTEM_SCHEDULE WHERE JOB_NAME = ?", jobName);
            return list.isEmpty() ? null : list.get(0);
        } catch (Exception e) {
            log.warn("更新调度任务失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 手动触发调度
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> triggerJob(String jobName) {
        log.info("手动触发调度: jobName={}", jobName);
        if (jdbcTemplate == null) {
            return null;
        }
        // 真实触发任务（原实现只更新时间戳，按钮点了等于没点）
        if (!dispatchJob(jobName)) {
            Map<String, Object> fail = new HashMap<>();
            fail.put("success", false);
            fail.put("message", "该任务不支持立即执行：" + jobName);
            return fail;
        }
        try {
            jdbcTemplate.update(
                    "UPDATE SYSTEM_SCHEDULE SET LAST_RUN_TIME = SYSDATE, NEXT_RUN_TIME = SYSDATE + 1 WHERE JOB_NAME = ?",
                    jobName);
            List<Map<String, Object>> list = jdbcTemplate.queryForList(
                    "SELECT JOB_NAME AS \"jobName\", JOB_TITLE AS \"jobTitle\", "
                    + "DESCRIPTION AS \"description\", "
                    + "CASE WHEN ENABLED = 1 THEN 1 ELSE 0 END AS \"enabled\", "
                    + "TO_CHAR(LAST_RUN_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"lastRunTime\", "
                    + "TO_CHAR(NEXT_RUN_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"nextRunTime\" "
                    + "FROM SYSTEM_SCHEDULE WHERE JOB_NAME = ?", jobName);
            return list.isEmpty() ? null : list.get(0);
        } catch (Exception e) {
            log.warn("触发调度任务失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * jobName → 真实任务方法分派。
     *
     * <p>只有 SYSTEM_SCHEDULE 中已登记且此处支持的任务才能「立即执行」，
     * 否则返回 false 由上层提示，而不是假装触发成功。</p>
     *
     * @param jobName 任务名
     * @return true=已触发；false=不支持或触发失败
     */
    private boolean dispatchJob(String jobName) {
        if (jobName == null) {
            return false;
        }
        try {
            switch (jobName) {
                case SchedulerControlService.JOB_SCHEMA_MONITOR:
                    schemaMonitorService.dailyCheck();
                    return true;
                case SchedulerControlService.JOB_SAMPLING:
                    scheduledSamplingService.scanAndExecute();
                    return true;
                case SchedulerControlService.JOB_ALERT_EVAL:
                    alertRuleEngineService.evaluateRules();
                    return true;
                case SchedulerControlService.JOB_SCORE_GLOBAL:
                    governanceScoreScheduler.dailyGlobalScore();
                    return true;
                case SchedulerControlService.JOB_SCORE_DEPT:
                    governanceScoreScheduler.dailyDeptScore();
                    return true;
                case SchedulerControlService.JOB_GROWTH_SNAPSHOT:
                    governanceScoreScheduler.dailyGrowthSnapshot();
                    return true;
                case SchedulerControlService.JOB_QUALITY_CHECK:
                    scheduledQualityCheckService.runDailyCheck();
                    return true;
                case SchedulerControlService.JOB_ASSET_SYNC:
                    scheduledAssetSyncService.runDailySync();
                    return true;
                default:
                    log.warn("未支持立即执行的任务: {}", jobName);
                    return false;
            }
        } catch (Exception e) {
            log.error("手动触发任务失败: jobName={}, 原因={}", jobName, e.getMessage(), e);
            return false;
        }
    }

    // ========== 系统配置 ==========

    /**
     * 获取系统配置
     */
    public Map<String, Object> getConfig() {
        log.info("获取系统配置");
        Map<String, Object> result = new HashMap<>();
        if (jdbcTemplate == null) {
            result.put("list", new ArrayList<>());
            result.put("total", 0);
            return result;
        }
        try {
            List<Map<String, Object>> list = jdbcTemplate.queryForList(
                    "SELECT ID AS \"id\", CONFIG_KEY AS \"configKey\", "
                    + "CONFIG_VALUE AS \"configValue\", DESCRIPTION AS \"description\", "
                    + "CONFIG_GROUP AS \"configGroup\", "
                    + "TO_CHAR(UPDATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"updateTime\" "
                    + "FROM SYSTEM_CONFIG ORDER BY CONFIG_GROUP, CONFIG_KEY");
            result.put("list", list);
            result.put("total", list.size());
        } catch (Exception e) {
            log.warn("查询系统配置失败（表 SYSTEM_CONFIG 可能不存在）: {}", e.getMessage());
            result.put("list", new ArrayList<>());
            result.put("total", 0);
        }
        return result;
    }

    /**
     * 更新系统配置
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> updateConfig(Map<String, Object> params) {
        log.info("更新系统配置: {}", params);
        if (jdbcTemplate == null) {
            return null;
        }
        try {
            jdbcTemplate.update(
                    "UPDATE SYSTEM_CONFIG SET CONFIG_VALUE = ?, UPDATE_TIME = SYSDATE WHERE CONFIG_KEY = ?",
                    params.get("configValue"), params.get("configKey"));
            List<Map<String, Object>> list = jdbcTemplate.queryForList(
                    "SELECT ID AS \"id\", CONFIG_KEY AS \"configKey\", "
                    + "CONFIG_VALUE AS \"configValue\", DESCRIPTION AS \"description\", "
                    + "CONFIG_GROUP AS \"configGroup\", "
                    + "TO_CHAR(UPDATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"updateTime\" "
                    + "FROM SYSTEM_CONFIG WHERE CONFIG_KEY = ?", params.get("configKey"));
            return list.isEmpty() ? null : list.get(0);
        } catch (Exception e) {
            log.warn("更新系统配置失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 更新系统配置（DTO 入参重载）
     */
    public Map<String, Object> updateConfig(SystemConfigUpdateRequest request) {
        Map<String, Object> params = new HashMap<>();
        params.put("configKey", request.getConfigKey());
        params.put("configValue", request.getConfigValue());
        return updateConfig(params);
    }

    // ========== 入口管理 ==========

    /**
     * 获取入口配置
     *
     * <p>SYSTEM_ENTRY 表结构：ROLE (主键), ENTRY_LIST (逗号分隔或 JSON 数组)。
     * 返回的 Map 中以 role 名（如 admin/business）为 key，对应入口列表的条目为 value。</p>
     */
    public Map<String, Object> getEntries() {
        log.info("获取入口配置");
        Map<String, Object> result = new HashMap<>();
        if (jdbcTemplate == null) {
            result.put("admin", Collections.emptyList());
            result.put("business", Collections.emptyList());
            return result;
        }
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT ROLE, ENTRY_LIST FROM SYSTEM_ENTRY");
            for (Map<String, Object> row : rows) {
                String role = String.valueOf(row.get("ROLE"));
                String entryListStr = String.valueOf(row.get("ENTRY_LIST"));
                List<String> entries;
                if (entryListStr == null || entryListStr.isEmpty() || "null".equals(entryListStr)) {
                    entries = Collections.emptyList();
                } else if (entryListStr.startsWith("[")) {
                    // JSON 数组格式
                    entries = parseEntryListJson(entryListStr);
                } else {
                    // 逗号分隔格式
                    entries = Arrays.asList(entryListStr.split("\\s*,\\s*"));
                }
                result.put(role.toLowerCase(), entries);
            }
            // 确保两个角色都有默认值
            result.putIfAbsent("admin", Collections.emptyList());
            result.putIfAbsent("business", Collections.emptyList());
        } catch (Exception e) {
            log.warn("查询入口配置失败（表 SYSTEM_ENTRY 可能不存在）: {}", e.getMessage());
            result.put("admin", Collections.emptyList());
            result.put("business", Collections.emptyList());
        }
        return result;
    }

    /**
     * 更新入口配置
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> updateEntries(Map<String, Object> params) {
        log.info("更新入口配置: {}", params);
        if (jdbcTemplate == null) {
            Map<String, Object> result = new HashMap<>();
            result.put("admin", Collections.emptyList());
            result.put("business", Collections.emptyList());
            return result;
        }
        try {
            @SuppressWarnings("unchecked")
            List<String> adminEntries = (List<String>) params.get("admin");
            @SuppressWarnings("unchecked")
            List<String> bizEntries = (List<String>) params.get("business");

            if (adminEntries != null) {
                String value = String.join(",", adminEntries);
                int rows = jdbcTemplate.update("UPDATE SYSTEM_ENTRY SET ENTRY_LIST = ?, UPDATE_TIME = SYSDATE WHERE ROLE = 'admin'", value);
                if (rows == 0) {
                    jdbcTemplate.update("INSERT INTO SYSTEM_ENTRY (ROLE, ENTRY_LIST, UPDATE_TIME) VALUES ('admin', ?, SYSDATE)", value);
                }
            }
            if (bizEntries != null) {
                String value = String.join(",", bizEntries);
                int rows = jdbcTemplate.update("UPDATE SYSTEM_ENTRY SET ENTRY_LIST = ?, UPDATE_TIME = SYSDATE WHERE ROLE = 'business'", value);
                if (rows == 0) {
                    jdbcTemplate.update("INSERT INTO SYSTEM_ENTRY (ROLE, ENTRY_LIST, UPDATE_TIME) VALUES ('business', ?, SYSDATE)", value);
                }
            }

            return getEntries();
        } catch (Exception e) {
            log.warn("更新入口配置失败: {}", e.getMessage());
            Map<String, Object> result = new HashMap<>();
            result.put("admin", Collections.emptyList());
            result.put("business", Collections.emptyList());
            return result;
        }
    }

    /**
     * 更新入口配置（DTO 入参重载）
     */
    public Map<String, Object> updateEntries(SystemEntriesUpdateRequest request) {
        Map<String, Object> params = new HashMap<>();
        if (request.getAdmin() != null) {
            params.put("admin", request.getAdmin());
        }
        if (request.getBusiness() != null) {
            params.put("business", request.getBusiness());
        }
        return updateEntries(params);
    }

    // ========== 辅助方法 ==========

    /**
     * 解析 JSON 数组格式的入口列表，如 ["dashboard","governance-score"]
     */
    private List<String> parseEntryListJson(String json) {
        List<String> result = new ArrayList<>();
        try {
            String trimmed = json.trim();
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                String inner = trimmed.substring(1, trimmed.length() - 1);
                if (!inner.trim().isEmpty()) {
                    String[] parts = inner.split(",");
                    for (String part : parts) {
                        String cleaned = part.trim().replaceAll("^\"|\"$", "").replaceAll("^'|'$", "");
                        if (!cleaned.isEmpty()) {
                            result.add(cleaned);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("解析入口列表 JSON 失败: {}", e.getMessage());
        }
        return result;
    }
}
