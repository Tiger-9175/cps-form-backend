package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceConstants;
import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.dao.ReviewRecordDao;
import avicit.form.datagovernance.dao.SchemaMonitorDao;
import avicit.form.datagovernance.entity.ChangeLog;
import avicit.form.datagovernance.entity.TableInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

@Service
@DS("lcqd")
public class DashboardService implements IDashboardService {

    @Autowired
    private SchemaStatService schemaStatService;

    @Autowired
    private ReviewStatService reviewStatService;

    @Autowired
    private SchemaMonitorDao schemaMonitorDao;

    @Autowired
    private ReviewRecordDao reviewRecordDao;

    @Value("${datagov.monitor-owner:LCQD}")
    private String monitorOwner;

    /**
     * 获取概要统计。
     *
     * @param tablespace String
     *
     * @return Map<String, Object> 结果键值对
     */
    public Map<String, Object> getSummary(String tablespace) {
        Map<String, Object> summary = new HashMap<>();
        String ts = schemaStatService.resolveTablespace(tablespace);

        summary.put("changes", schemaStatService.buildChangeStat());
        summary.put("issues", schemaStatService.buildIssueStat());
        summary.put("missingFK", schemaStatService.buildMissingFKStat(ts));
        summary.put("orphanTables", schemaStatService.buildOrphanTableStat(ts));
        summary.put("overview", schemaStatService.buildOverview(ts));

        return summary;
    }

    /**
     * 获取RecentActivities。
     *
     * @return List<Map<String, Object>> 结果列表
     */
    public List<Map<String, Object>> getRecentActivities() {
        List<Map<String, Object>> activities = new ArrayList<>();

        ChangeLog changeParams = new ChangeLog();
        changeParams.setDays(7);
        List<Map<String, Object>> changes = EntityConvertUtil.toMapList(schemaMonitorDao.getChangeLogs(changeParams));
        for (Map<String, Object> c : changes) {
            Map<String, Object> activity = new HashMap<>();
            activity.put("id", "change-" + c.getOrDefault("id", ""));
            activity.put("type", "change");
            activity.put("typeLabel", "变更");
            String tableName = String.valueOf(c.getOrDefault("tableName", ""));
            String changeType = String.valueOf(c.getOrDefault("changeType", ""));
            String columnName = String.valueOf(c.getOrDefault("columnName", ""));
            String changeDesc = changeType.equals(DataGovernanceConstants.CHANGE_TYPE_ADD_COLUMN) ? "新增字段"
                : changeType.equals(DataGovernanceConstants.CHANGE_TYPE_MODIFY_COLUMN) ? "修改字段"
                : changeType.equals(DataGovernanceConstants.CHANGE_TYPE_MODIFY_TYPE) ? "修改字段类型"
                : changeType.equals(DataGovernanceConstants.CHANGE_TYPE_DROP_COLUMN) ? "删除字段"
                : changeType.equals(DataGovernanceConstants.CHANGE_TYPE_ADD_INDEX) ? "新增索引" : changeType;
            activity.put("description", tableName + " " + changeDesc + " " + columnName);
            activity.put("time", c.getOrDefault("changeTime", ""));
            // 2026-08-31 对照菜单修补：变更管理组已隐藏，变更动态改跳血缘分析（表结构变更下钻影响面）
            activity.put("routePath", "/db-monitor/lineage-analysis");
            activities.add(activity);
        }

        List<Map<String, Object>> issues = EntityConvertUtil.toMapList(schemaMonitorDao.findAllIssues());
        for (Map<String, Object> i : issues) {
            if (!DataGovernanceConstants.STATUS_OPEN.equals(String.valueOf(i.getOrDefault("status", "")))) continue;
            Map<String, Object> activity = new HashMap<>();
            activity.put("id", "issue-" + i.getOrDefault("id", ""));
            activity.put("type", "issue");
            activity.put("typeLabel", "质量问题");
            String tableName = String.valueOf(i.getOrDefault("tableName", ""));
            String columnName = String.valueOf(i.getOrDefault("columnName", ""));
            String ruleName = String.valueOf(i.getOrDefault("ruleName", ""));
            String issueType = String.valueOf(i.getOrDefault("issueType", ""));
            activity.put("description", tableName + (columnName.isEmpty() ? "" : "." + columnName) + " " + (ruleName.isEmpty() ? issueType : ruleName));
            activity.put("time", i.getOrDefault("foundTime", ""));
            activity.put("routePath", "/db-monitor/issues");
            activities.add(activity);
        }

        List<Map<String, Object>> reviews = reviewRecordDao.selectList(new HashMap<>());
        int reviewLimit = Math.min(reviews.size(), 3);
        for (int idx = Math.max(0, reviews.size() - reviewLimit); idx < reviews.size(); idx++) {
            Map<String, Object> r = reviews.get(idx);
            Map<String, Object> activity = new HashMap<>();
            activity.put("id", "review-" + r.getOrDefault("id", ""));
            activity.put("type", "review");
            activity.put("typeLabel", "审查");
            String action = String.valueOf(r.getOrDefault("action", ""));
            String actionDesc = action.equals(DataGovernanceConstants.REVIEW_ACTION_APPROVE) ? "通过"
                : action.equals(DataGovernanceConstants.REVIEW_ACTION_REJECT) ? "拒绝"
                : action.equals(DataGovernanceConstants.REVIEW_ACTION_ADD) ? "新增" : action;
            String childTable = String.valueOf(r.getOrDefault("childTable", ""));
            String childColumn = String.valueOf(r.getOrDefault("childColumn", ""));
            String parentTable = String.valueOf(r.getOrDefault("parentTable", ""));
            String parentColumn = String.valueOf(r.getOrDefault("parentColumn", ""));
            activity.put("description", actionDesc + " " + childTable + "." + childColumn + " → " + parentTable + "." + parentColumn);
            activity.put("time", r.getOrDefault("reviewTime", ""));
            activity.put("routePath", "/db-monitor/review-history");
            activities.add(activity);
        }

        activities.sort((a, b) -> String.valueOf(b.getOrDefault("time", ""))
            .compareTo(String.valueOf(a.getOrDefault("time", ""))));
        return activities.subList(0, Math.min(activities.size(), 10));
    }

    // getChangeTrend() 已于 2026-09-01 随变更管理模块取消而下线（前端无消费者）

    public List<Map<String, Object>> getIssueDistribution() {
        return schemaStatService.getIssueDistribution();
    }

    public List<Map<String, String>> getMissingFKTables(String tablespace) {
        return schemaStatService.getMissingFKTables(tablespace);
    }

    public List<Map<String, String>> getOrphanTables(String tablespace) {
        return schemaStatService.getOrphanTables(tablespace);
    }

    public Map<String, Object> getOverviewData() {
        return schemaStatService.getOverviewData();
    }

    public List<Map<String, Object>> getQualityTrend() {
        return reviewStatService.getQualityTrend();
    }

    public Map<String, Object> getChangeStats() {
        return reviewStatService.getChangeStats();
    }

    public Map<String, Object> getAlertStats() {
        return reviewStatService.getAlertStats();
    }

    public int getChangeCount(int days) {
        return schemaStatService.getChangeCount(days);
    }

    public int getOpenIssueCount() {
        return schemaStatService.getOpenIssueCount();
    }

    public int getMissingFKCount(String tablespace) {
        return schemaStatService.getMissingFKCount(tablespace);
    }

    public int getOrphanTableCount(String tablespace) {
        return schemaStatService.getOrphanTableCount(tablespace);
    }

    public int getTablespaceCount(String tablespace) {
        return schemaStatService.getTablespaceCount(tablespace);
    }

    public int getTableCount(String tablespace) {
        return schemaStatService.getTableCount(tablespace);
    }

    public int getRelationCount() {
        return schemaStatService.getRelationCount();
    }

    public int getAutoDiscoveredCount() {
        return schemaStatService.getAutoDiscoveredCount();
    }

    public int getManualConfiguredCount() {
        return schemaStatService.getManualConfiguredCount();
    }

    public int getPendingReviewCount() {
        return schemaStatService.getPendingReviewCount();
    }

    public int getCrossTablespaceRelationCount() {
        return schemaStatService.getCrossTablespaceRelationCount();
    }

    public int getSameTablespaceRelationCount() {
        return schemaStatService.getSameTablespaceRelationCount();
    }

    public String getLastScanTime() {
        return schemaStatService.getLastScanTime();
    }

    public String getDbStatus() {
        return schemaStatService.getDbStatus();
    }

    public String getDbVersion() {
        return schemaStatService.getDbVersion();
    }

    public List<Map<String, Object>> getChangeSubStats() {
        return schemaStatService.getChangeSubStats();
    }

    public List<Map<String, Object>> getIssueSubStats() {
        return schemaStatService.getIssueSubStats();
    }

    public List<Map<String, Object>> getMissingFKSubStats(String tablespace) {
        return schemaStatService.getMissingFKSubStats(tablespace);
    }

    public List<Map<String, Object>> getOrphanTableSubStats(String tablespace) {
        return schemaStatService.getOrphanTableSubStats(tablespace);
    }
}
