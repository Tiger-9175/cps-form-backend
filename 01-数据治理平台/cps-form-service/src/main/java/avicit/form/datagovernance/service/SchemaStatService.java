package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.common.QualityIssueTypeDict;
import avicit.form.datagovernance.dto.DimensionScoreVO;
import avicit.form.datagovernance.dto.ScoreSummaryVO;
import avicit.form.datagovernance.dao.DataApiConfigDao;
import avicit.form.datagovernance.dao.QualityRuleDao;
import avicit.form.datagovernance.dao.SchemaMonitorDao;
import avicit.form.datagovernance.dao.SensitiveDiscoveryResultMapper;
import avicit.form.datagovernance.dao.TableAccessStatsDao;
import avicit.form.datagovernance.entity.DataApiConfig;
import avicit.form.datagovernance.entity.QualityRule;
import avicit.form.datagovernance.entity.SensitiveDiscoveryResult;
import avicit.form.datagovernance.entity.TableInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

@Service
@DS("lcqd")
public class SchemaStatService {

    private static final Logger log = LoggerFactory.getLogger(SchemaStatService.class);

    @Autowired
    private SchemaMonitorDao schemaMonitorDao;

    @Autowired
    private QualityRuleDao qualityRuleDao;

    @Autowired
    private TableAccessStatsDao tableAccessStatsDao;

    @Autowired
    private DataApiConfigDao dataApiConfigDao;

    @Autowired
    private SensitiveDiscoveryResultMapper sensitiveDiscoveryResultMapper;

    @Autowired
    private StandardDashboardService standardDashboardService;

    @Autowired
    private GovernanceScoreService governanceScoreService;

    /**
     * 质量问题服务（用于取真实「数据质量分」）。
     * 注意：本类与 QualityIssueServiceImpl 不构成循环依赖 ——
     * 后者只依赖 QualityIssueMapper / SchemaMonitorDao / JdbcTemplate。
     */
    @Autowired
    private IQualityIssueService qualityIssueService;

    String resolveTablespace(String tablespace) {
        if (tablespace == null || tablespace.trim().isEmpty()) {
            return null;
        }
        return tablespace.trim();
    }

    /** 构建变更统计卡片。 */
    public Map<String, Object> buildChangeStat() {
        Map<String, Object> changes = new HashMap<>();
        int changeCount7Days = schemaMonitorDao.getChangeCount(7);
        int changeCount14Days = schemaMonitorDao.getChangeCount(14);
        int changeCount7DaysPrior = changeCount14Days - changeCount7Days;
        changes.put("total", changeCount7Days);
        // A 方案（2026-09-12）：趋势箭头一律由 trendValue 派生。
        // 原实现分母为 0 时仍判定 "up" 而 trendValue 恒为 0，前端渲染成 "↑0% 较上周" 的虚假上升信号。
        double changeTrendVal = changeCount7DaysPrior > 0
                ? Math.round((changeCount7Days - changeCount7DaysPrior) * 100.0 / changeCount7DaysPrior * 10.0) / 10.0
                : 0.0;
        changes.put("trend", changeTrendVal > 0 ? "up" : changeTrendVal < 0 ? "down" : "flat");
        changes.put("trendValue", changeTrendVal);
        changes.put("subStats", schemaMonitorDao.getChangeSubStats());
        changes.put("icon", "reload");
        changes.put("color", "blue");
        changes.put("tabKey", "1");
        return changes;
    }

    /** 构建问题统计卡片。 */
    public Map<String, Object> buildIssueStat() {
        Map<String, Object> issues = new HashMap<>();
        int openIssues = schemaMonitorDao.getOpenIssueCount();
        int recentIssues = schemaMonitorDao.getIssuesFoundInDays(7);
        int priorIssues = schemaMonitorDao.getIssuesFoundInDays(14) - recentIssues;
        issues.put("total", openIssues);
        // A 方案（2026-09-12）：同 buildChangeStat —— 箭头由 trendValue 派生，杜绝 "↑0%"。
        double issueTrendVal = priorIssues > 0
                ? Math.round((recentIssues - priorIssues) * 100.0 / priorIssues * 10.0) / 10.0
                : 0.0;
        issues.put("trend", issueTrendVal > 0 ? "up" : issueTrendVal < 0 ? "down" : "flat");
        issues.put("trendValue", issueTrendVal);
        issues.put("subStats", schemaMonitorDao.getIssueSubStats());
        issues.put("icon", "warning");
        issues.put("color", "red");
        issues.put("tabKey", "2");
        return issues;
    }

    /** 构建缺少外键统计卡片。 */
    public Map<String, Object> buildMissingFKStat(String ts) {
        Map<String, Object> missingFK = new HashMap<>();
        missingFK.put("total", schemaMonitorDao.getMissingFKCount(ts));
        missingFK.put("trend", "flat");
        missingFK.put("trendValue", 0);
        missingFK.put("subStats", schemaMonitorDao.getMissingFKSubStats(ts));
        missingFK.put("icon", "link");
        missingFK.put("color", "orange");
        missingFK.put("tabKey", "6");
        return missingFK;
    }

    /** 构建孤立表统计卡片。 */
    public Map<String, Object> buildOrphanTableStat(String ts) {
        Map<String, Object> orphanTables = new HashMap<>();
        orphanTables.put("total", schemaMonitorDao.getOrphanTableCount(ts));
        orphanTables.put("trend", "flat");
        orphanTables.put("trendValue", 0.0);
        orphanTables.put("subStats", schemaMonitorDao.getOrphanTableSubStats(ts));
        orphanTables.put("icon", "apartment");
        orphanTables.put("color", "purple");
        orphanTables.put("tabKey", "5");
        return orphanTables;
    }

    /** 构建概览统计（含健康度评分）。 */
    public Map<String, Object> buildOverview(String ts) {
        Map<String, Object> overview = new HashMap<>();
        overview.put("totalTablespaces", schemaMonitorDao.getTablespaceCount(ts));
        overview.put("totalTables", schemaMonitorDao.getTableCount(ts));
        overview.put("totalRelations", schemaMonitorDao.getRelationCount());
        overview.put("autoDiscovered", schemaMonitorDao.getAutoDiscoveredCount());
        overview.put("manuallyConfigured", schemaMonitorDao.getManualConfiguredCount());
        overview.put("pendingReview", schemaMonitorDao.getPendingReviewCount());
        overview.put("crossTablespaceRelations", schemaMonitorDao.getCrossTablespaceRelationCount());
        overview.put("sameTablespaceRelations", schemaMonitorDao.getSameTablespaceRelationCount());
        overview.put("lastScanTime", schemaMonitorDao.getLastScanTime());
        overview.put("dbStatus", schemaMonitorDao.getDbStatus());

        Map<String, Object> coverage = EntityConvertUtil.toMap(schemaMonitorDao.getRelationCoverage());
        long configured = coverage != null ? ((Number) coverage.getOrDefault("configuredCount", 0L)).longValue() : 0L;
        long estimated = coverage != null ? ((Number) coverage.getOrDefault("estimatedTotal", 0L)).longValue() : 0L;
        double coverageRate = estimated > 0 ? Math.min(configured * 100.0 / estimated, 100.0) : 0;
        int totalOpenIssues = schemaMonitorDao.getOpenIssueCount();
        int totalTables = schemaMonitorDao.getTableCount(null);
        double issueRate = totalTables > 0 ? Math.min(totalOpenIssues * 100.0 / totalTables, 100.0) : 0;
        int changeCount = schemaMonitorDao.getChangeCount(7);
        double covScore = coverageRate >= 80 ? 100 : coverageRate >= 50 ? 70 : 40;
        double issScore = issueRate <= 5 ? 100 : issueRate <= 15 ? 70 : 40;
        double chgScore = changeCount <= 10 ? 100 : changeCount <= 20 ? 70 : 40;
        int healthScore = (int) Math.round(covScore * 0.4 + issScore * 0.3 + chgScore * 0.3);
        String healthGrade = healthScore >= 80 ? "A" : healthScore >= 60 ? "B" : healthScore >= 40 ? "C" : "D";
        overview.put("relationCoverage", Math.round(coverageRate * 10.0) / 10.0);
        overview.put("healthScore", healthScore);
        overview.put("healthGrade", healthGrade);
        overview.put("dbVersion", schemaMonitorDao.getDbVersion());
        // V5.3 P0 治理域快照：质量/安全/标准/服务/治理 5 段，全部基于真实数据源统计
        appendGovernanceSnapshots(overview, totalTables, totalOpenIssues);
        return overview;
    }

    /**
     * 补充 V5.3 P0 治理域快照统计（质量/安全/标准/服务/治理 5 段）。
     *
     * <p>各段独立容错：单段数据源异常不影响其它段与既有概览统计，失败段返回 0 兜底。</p>
     *
     * @param overview       概览 Map（就地追加键值）
     * @param totalTables    总表数（覆盖率/合格率分母）
     * @param totalOpenIssues 当前开放问题数（质量合格率依据）
     */
    private void appendGovernanceSnapshots(Map<String, Object> overview, int totalTables, int totalOpenIssues) {
        // ========== 数据质量 ==========
        // 规则数只统计「启用」的规则，与「监控配置 → 检查规则」页口径一致
        // （原实现用 findAllRules().size() 含停用规则，比页面显示的启用数虚高）。
        int qualityRuleCount = 0;
        int qualityRuleTotal = 0;
        try {
            List<QualityRule> rules = qualityRuleDao.findAllRules();
            if (rules != null) {
                qualityRuleTotal = rules.size();
                for (QualityRule r : rules) {
                    String en = r.getEnabled();
                    if (en != null && ("true".equalsIgnoreCase(en) || "1".equals(en))) {
                        qualityRuleCount++;
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[Dashboard] 质量规则统计失败，按 0 处理", e);
        }
        overview.put("qualityRuleCount", qualityRuleCount);
        overview.put("qualityRuleTotal", qualityRuleTotal);
        overview.put("activeQualityIssues", totalOpenIssues);

        // 【2026-09-12】原 qualityPassRate / gatePassRate = 100 − 未闭环数/表数，
        // 不是「合格率」而是自造指标：未闭环数 ≥ 表数时被 Math.min 封顶为 0%，
        // 且与质量模块的「数据质量分」语义冲突（一个叫质量却两套数）。
        // 现改为直接复用质量模块的真实质量分（按问题族加权扣分），两处口径一致。
        try {
            Map<String, Object> qs = qualityIssueService.getQualityScore();
            if (qs != null) {
                overview.put("qualityScore", qs.get("score"));
                overview.put("qualityLevel", qs.get("level"));
                overview.put("qualityLevelText", qs.get("levelText"));
                overview.put("qualityFamilyCount", qs.get("familyCount"));
                overview.put("qualityClosedFamilies", qs.get("closedFamilies"));
                overview.put("qualityScoreAlgorithm", qs.get("algorithm"));
            }
        } catch (Exception e) {
            log.warn("[Dashboard] 质量分统计失败，按缺省处理", e);
        }

        // ========== 数据安全 ==========
        Map<String, Object> accessStats = null;
        try {
            accessStats = tableAccessStatsDao.getStats();
        } catch (Exception e) {
            log.warn("[Dashboard] 资产访问统计失败，安全域按 0 处理", e);
        }
        long classifiedTables = toLong(accessStats, "sensitiveTables");
        overview.put("classifiedTables", classifiedTables);
        double classifyCoverage = totalTables > 0
                ? Math.round(classifiedTables * 100.0 / totalTables * 10.0) / 10.0
                : 0;
        overview.put("classifyCoverage", classifyCoverage);
        long sensitiveTables = 0L;
        try {
            List<SensitiveDiscoveryResult> results = sensitiveDiscoveryResultMapper.selectList();
            if (results != null) {
                sensitiveTables = results.stream()
                        .map(SensitiveDiscoveryResult::getTableName)
                        .filter(t -> t != null && !t.trim().isEmpty())
                        .distinct()
                        .count();
            }
        } catch (Exception e) {
            log.warn("[Dashboard] 敏感发现结果统计失败，按 0 处理", e);
        }
        overview.put("sensitiveTables", sensitiveTables);

        // ========== 数据标准 ==========
        Map<String, Object> std = null;
        try {
            std = standardDashboardService.getSummary();
        } catch (Exception e) {
            log.warn("[Dashboard] 标准模块汇总失败，按 0 处理", e);
        }
        overview.put("standardItemCount", toLong(std, "itemCount"));
        overview.put("boundFieldCount", toLong(std, "bindingCount"));
        Object cov = std != null ? std.get("complianceRate") : null;
        overview.put("standardCoverage", cov instanceof Number ? ((Number) cov).doubleValue() : 0);

        // ========== 数据服务 ==========
        int activeApiCount = 0;
        try {
            List<DataApiConfig> publishedApis = dataApiConfigDao.findAllPublished();
            activeApiCount = publishedApis != null ? publishedApis.size() : 0;
        } catch (Exception e) {
            log.warn("[Dashboard] API 统计失败，按 0 处理", e);
        }
        overview.put("activeApiCount", activeApiCount);
        // 调用量暂取资产访问统计的近 7 天访问次数（API 调用日志暂无写入实现）
        overview.put("monthlyApiCalls", toLong(accessStats, "totalAccess7d"));

        // ========== 治理运营 ==========
        try {
            ScoreSummaryVO score = governanceScoreService.getSummary(null, null);
            if (score != null && score.getTotalScore() != null) {
                int gs = score.getTotalScore().intValue();
                overview.put("governanceScore", gs);
                overview.put("governanceGrade", score.getScoreGrade());
                overview.put("dcmmLevel", dcmmLevelFromScore(gs));
                List<Map<String, Object>> dims = new ArrayList<>();
                if (score.getDimensions() != null) {
                    for (DimensionScoreVO d : score.getDimensions()) {
                        Map<String, Object> dm = new HashMap<>();
                        dm.put("name", d.getName());
                        dm.put("score", d.getScore() != null ? d.getScore().doubleValue() : 0);
                        dims.add(dm);
                    }
                }
                overview.put("dimensionScores", dims);
            }
        } catch (Exception e) {
            log.warn("[Dashboard] 治理评分统计失败，治理域按缺省处理", e);
        }
    }

    /** 从统计 Map 中安全取 long 值（Map 为空或值缺失时返回 0）。 */
    private long toLong(Map<String, Object> map, String key) {
        if (map == null) {
            return 0L;
        }
        Object v = map.get(key);
        if (v instanceof Number) {
            return ((Number) v).longValue();
        }
        return 0L;
    }

    /** 治理评分 → DCMM 等级映射（1-5 级）。 */
    private String dcmmLevelFromScore(int score) {
        if (score >= 90) {
            return "5";
        }
        if (score >= 75) {
            return "4";
        }
        if (score >= 60) {
            return "3";
        }
        if (score >= 45) {
            return "2";
        }
        return "1";
    }

    public int getChangeCount(int days) {
        return schemaMonitorDao.getChangeCount(days);
    }

    public int getOpenIssueCount() {
        return schemaMonitorDao.getOpenIssueCount();
    }

    public int getMissingFKCount(String tablespace) {
        return schemaMonitorDao.getMissingFKCount(resolveTablespace(tablespace));
    }

    public int getOrphanTableCount(String tablespace) {
        return schemaMonitorDao.getOrphanTableCount(resolveTablespace(tablespace));
    }

    public int getTablespaceCount(String tablespace) {
        return schemaMonitorDao.getTablespaceCount(resolveTablespace(tablespace));
    }

    public int getTableCount(String tablespace) {
        return schemaMonitorDao.getTableCount(resolveTablespace(tablespace));
    }

    public int getRelationCount() {
        return schemaMonitorDao.getRelationCount();
    }

    public int getAutoDiscoveredCount() {
        return schemaMonitorDao.getAutoDiscoveredCount();
    }

    public int getManualConfiguredCount() {
        return schemaMonitorDao.getManualConfiguredCount();
    }

    public int getPendingReviewCount() {
        return schemaMonitorDao.getPendingReviewCount();
    }

    public int getCrossTablespaceRelationCount() {
        return schemaMonitorDao.getCrossTablespaceRelationCount();
    }

    public int getSameTablespaceRelationCount() {
        return schemaMonitorDao.getSameTablespaceRelationCount();
    }

    public String getLastScanTime() {
        return schemaMonitorDao.getLastScanTime();
    }

    public String getDbStatus() {
        return schemaMonitorDao.getDbStatus();
    }

    public String getDbVersion() {
        return schemaMonitorDao.getDbVersion();
    }

    public List<Map<String, Object>> getChangeSubStats() {
        return EntityConvertUtil.toMapList(schemaMonitorDao.getChangeSubStats());
    }

    public List<Map<String, Object>> getIssueSubStats() {
        return EntityConvertUtil.toMapList(schemaMonitorDao.getIssueSubStats());
    }

    public List<Map<String, Object>> getMissingFKSubStats(String tablespace) {
        return EntityConvertUtil.toMapList(schemaMonitorDao.getMissingFKSubStats(resolveTablespace(tablespace)));
    }

    public List<Map<String, Object>> getOrphanTableSubStats(String tablespace) {
        return EntityConvertUtil.toMapList(schemaMonitorDao.getOrphanTableSubStats(resolveTablespace(tablespace)));
    }

    // getChangeTrend() 已于 2026-09-01 随变更管理模块取消而下线（前端无消费者）

    /**
     * 问题类型分布（未闭环口径）。
     *
     * <p>类型中文名与颜色统一由 {@link QualityIssueTypeDict} 映射。
     * 原先该映射写在 SchemaMonitorMapper 的 SQL CASE 里（仅覆盖 5 种类型），
     * 新增类型会落 ELSE → 饼图显示英文代码且颜色统一灰色；
     * 2026-09-12 已移除该 SQL 副本，改为在此处统一映射，与质量问题页同一份字典。</p>
     *
     * @return 分布列表，每项含 type / typeName / count / color
     */
    public List<Map<String, Object>> getIssueDistribution() {
        List<Map<String, Object>> rows = EntityConvertUtil.toMapList(schemaMonitorDao.getIssueDistribution());
        for (Map<String, Object> row : rows) {
            Object type = row.get("type");
            String code = type == null ? null : String.valueOf(type);
            row.put("typeName", QualityIssueTypeDict.text(code));
            row.put("color", QualityIssueTypeDict.color(code));
        }
        return rows;
    }

    /**
     * 获取MissingFKTables。
     *
     * @param tablespace String
     *
     * @return List<Map<String, String>> 结果列表
     */
    public List<Map<String, String>> getMissingFKTables(String tablespace) {
        List<TableInfo> tables = schemaMonitorDao.getMissingFKTables(resolveTablespace(tablespace));
        List<Map<String, String>> result = new ArrayList<>();
        for (TableInfo t : tables) {
            Map<String, String> m = new HashMap<>();
            m.put("tableName", t.getTableName());
            m.put("tablespace", t.getTablespace());
            result.add(m);
        }
        return result;
    }

    /**
     * 获取OrphanTables。
     *
     * @param tablespace String
     *
     * @return List<Map<String, String>> 结果列表
     */
    public List<Map<String, String>> getOrphanTables(String tablespace) {
        List<TableInfo> tables = schemaMonitorDao.getOrphanTables(resolveTablespace(tablespace));
        List<Map<String, String>> result = new ArrayList<>();
        for (TableInfo t : tables) {
            Map<String, String> m = new HashMap<>();
            m.put("tableName", t.getTableName());
            m.put("tablespace", t.getTablespace());
            result.add(m);
        }
        return result;
    }

    /**
     * 获取OverviewData。
     *
     * @return Map<String, Object> 结果键值对
     */
    public Map<String, Object> getOverviewData() {
        Map<String, Object> overview = new HashMap<>();
        overview.put("totalTablespaces", schemaMonitorDao.getTablespaceCount(null));
        overview.put("totalTables", schemaMonitorDao.getTableCount(null));
        overview.put("totalRelations", schemaMonitorDao.getRelationCount());
        overview.put("autoDiscovered", schemaMonitorDao.getAutoDiscoveredCount());
        overview.put("manuallyConfigured", schemaMonitorDao.getManualConfiguredCount());
        overview.put("pendingReview", schemaMonitorDao.getPendingReviewCount());
        overview.put("lastScanTime", schemaMonitorDao.getLastScanTime());
        Map<String, Object> coverage = EntityConvertUtil.toMap(schemaMonitorDao.getRelationCoverage());
        long configured = coverage != null ? ((Number) coverage.getOrDefault("configuredCount", 0L)).longValue() : 0L;
        long estimated = coverage != null ? ((Number) coverage.getOrDefault("estimatedTotal", 0L)).longValue() : 0L;
        double coverageRate = estimated > 0 ? Math.min(configured * 100.0 / estimated, 100.0) : 0;
        overview.put("relationCoverage", Math.round(coverageRate * 10.0) / 10.0);
        return overview;
    }
}
