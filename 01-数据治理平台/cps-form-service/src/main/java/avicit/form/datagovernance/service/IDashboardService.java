package avicit.form.datagovernance.service;

import java.util.List;
import java.util.Map;

public interface IDashboardService {

    Map<String, Object> getSummary(String tablespace);

    List<Map<String, Object>> getRecentActivities();

    // getChangeTrend() 已于 2026-09-01 随变更管理模块取消而下线（前端无消费者）

    List<Map<String, Object>> getIssueDistribution();

    List<Map<String, String>> getMissingFKTables(String tablespace);

    List<Map<String, String>> getOrphanTables(String tablespace);

    Map<String, Object> getOverviewData();

    List<Map<String, Object>> getQualityTrend();

    Map<String, Object> getChangeStats();

    Map<String, Object> getAlertStats();

    int getChangeCount(int days);

    int getOpenIssueCount();

    int getMissingFKCount(String tablespace);

    int getOrphanTableCount(String tablespace);

    int getTablespaceCount(String tablespace);

    int getTableCount(String tablespace);

    int getRelationCount();

    int getAutoDiscoveredCount();

    int getManualConfiguredCount();

    int getPendingReviewCount();

    int getCrossTablespaceRelationCount();

    int getSameTablespaceRelationCount();

    String getLastScanTime();

    String getDbStatus();

    String getDbVersion();

    List<Map<String, Object>> getChangeSubStats();

    List<Map<String, Object>> getIssueSubStats();

    List<Map<String, Object>> getMissingFKSubStats(String tablespace);

    List<Map<String, Object>> getOrphanTableSubStats(String tablespace);
}
