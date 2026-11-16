package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.ClassificationScanResultDao;
import avicit.form.datagovernance.dao.DataStandardBindingDao;
import avicit.form.datagovernance.dao.QualityCheckDao;
import avicit.form.datagovernance.dao.RelationConfigDao;
import avicit.form.datagovernance.dao.SchemaMonitorDao;
import avicit.form.datagovernance.dao.TableBusinessMetaDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 6 维度评分计算引擎。
 * <p>
 * 从 GovernanceScoreService 拆分而来，负责数据质量、关系完整性、标准合规、
 * 分类分级覆盖、资产完整度、变更健康度六个维度的独立评分计算。
 * </p>
 *
 * @author OracleTrac Team
 * @since V3.6.0（拆分自 GovernanceScoreService）
 */
@Service
@DS("lcqd")
public class DimensionScoreCalculator {

    private static final Logger log = LoggerFactory.getLogger(DimensionScoreCalculator.class);

    /** 默认权重 */
    public static final Map<String, Integer> DEFAULT_WEIGHTS = new LinkedHashMap<>();
    static {
        DEFAULT_WEIGHTS.put("QUALITY",  25);
        DEFAULT_WEIGHTS.put("RELATION", 20);
        DEFAULT_WEIGHTS.put("STANDARD", 20);
        DEFAULT_WEIGHTS.put("CLASSIFY", 15);
        DEFAULT_WEIGHTS.put("ASSET",    10);
        DEFAULT_WEIGHTS.put("CHANGE",   10);
    }

    @Autowired
    private QualityCheckDao qualityCheckDao;
    @Autowired
    private SchemaMonitorDao schemaMonitorDao;
    @Autowired
    private RelationConfigDao relationConfigDao;
    @Autowired
    private ClassificationScanResultDao classificationScanResultDao;
    @Autowired
    private TableBusinessMetaDao tableBusinessMetaDao;
    @Autowired
    private DataStandardBindingDao dataStandardBindingDao;

    @Autowired
    private StandardComplianceChecker complianceChecker;

    /**
     * 计算6个维度的得分
     */
    public Map<String, BigDecimal> calculate6Dimensions(List<String> tables) {
        if (tables == null || tables.isEmpty()) {
            Map<String, BigDecimal> zero = new LinkedHashMap<>();
            for (String dim : DEFAULT_WEIGHTS.keySet()) {
                zero.put(dim, BigDecimal.ZERO);
            }
            return zero;
        }

        int totalTables = tables.size();

        Map<String, BigDecimal> scores = new LinkedHashMap<>();

        // 维度1: 数据质量 — 简化版，实际需查询 DG_QUALITY_ISSUE 等表
        // 默认给75分基值，上线后替换为真实计算
        scores.put("QUALITY", calcQualityScore(tables, totalTables));

        // 维度2: 关系完整性 — 简化版
        scores.put("RELATION", calcRelationScore(tables, totalTables));

        // 维度3: 标准合规 — 简化版
        scores.put("STANDARD", calcStandardScore(tables, totalTables));

        // 维度4: 分类分级覆盖 — 简化版
        scores.put("CLASSIFY", calcClassifyScore(tables, totalTables));

        // 维度5: 资产完整度 — 简化版
        scores.put("ASSET", calcAssetScore(tables, totalTables));

        // 维度6: 变更健康度 — 简化版
        scores.put("CHANGE", calcChangeScore(tables, totalTables));

        return scores;
    }

    /**
     * 质量得分计算 — 接入 DG_QUALITY_ISSUE + QUALITY_CHECK_RULE
     * <p>公式：issueDensity(80%) + ruleCoverage(20%)</p>
     * <ul>
     *   <li>issueDensity = max(0, (1 - openIssues/totalTables) × 80)</li>
     *   <li>ruleCoverage = min(100, coveredTables/totalTables × 20)</li>
     * </ul>
     * @param tables      表名列表
     * @param totalTables 表总数
     * @return 质量维度得分 (0-100)
     */
    public BigDecimal calcQualityScore(List<String> tables, int totalTables) {
        if (tables == null || tables.isEmpty() || totalTables == 0) {
            return BigDecimal.valueOf(75);
        }

        int openIssues = qualityCheckDao.countOpenIssuesByTables(tables);
        int coveredTables = qualityCheckDao.countTablesWithActiveQualityRules(tables);

        double issueDensity = Math.max(0, (1.0 - (double) openIssues / totalTables)) * 80.0;
        double ruleCoverage = Math.min(100.0, (double) coveredTables / totalTables * 20.0);

        double score = issueDensity + ruleCoverage;
        log.debug("[GovernanceScore] QUALITY: tables={}, openIssues={}, coveredTables={}, score={}",
                  totalTables, openIssues, coveredTables, score);
        return BigDecimal.valueOf(Math.max(0, Math.min(100, Math.round(score))));
    }

    /**
     * 关系完整性得分 — 接入 TABLE_RELATION_CONFIG
     * <p>公式：relationCoverage(70%) + relationQuality(30%)</p>
     * <ul>
     *   <li>relationCoverage = tblWithRelation/totalTables × 70</li>
     *   <li>relationQuality = (totalRelations > 0 ? approvedRelations/totalRelations : 0) × 30</li>
     * </ul>
     * @param tables      表名列表
     * @param totalTables 表总数
     * @return 关系完整性得分 (0-100)
     */
    public BigDecimal calcRelationScore(List<String> tables, int totalTables) {
        if (tables == null || tables.isEmpty() || totalTables == 0) {
            return BigDecimal.valueOf(70);
        }

        int tablesWithRelation = relationConfigDao.countTablesWithAnyRelation(tables);
        int approvedRelations = relationConfigDao.countApprovedRelationsByTables(tables);
        int totalRelations = relationConfigDao.countTotalRelationsByTables(tables);

        double coverage = (double) tablesWithRelation / totalTables * 70.0;
        double quality = totalRelations > 0 ? (double) approvedRelations / totalRelations * 30.0 : 0;

        double score = coverage + quality;
        log.debug("[GovernanceScore] RELATION: tables={}, withRelation={}, approved={}/{} score={}",
                  totalTables, tablesWithRelation, approvedRelations, totalRelations, score);
        return BigDecimal.valueOf(Math.max(0, Math.min(100, Math.round(score))));
    }

    /**
     * 标准合规得分 — 接入 DATA_STANDARD_BINDING
     * <p>Phase2：在计算前先调用 {@link StandardComplianceChecker#checkAndUpdateStandardCompliance(List)} 刷新 IS_COMPLIANT 状态，
     * 确保合规率基于最新落标检查结果。</p>
     * <p>公式：bindingRate(60%) + complianceRate(40%)</p>
     * <ul>
     *   <li>bindingRate = boundTables/totalTables × 60</li>
     *   <li>complianceRate = compliantBindings/totalBindings × 40（无绑定时按0计）</li>
     * </ul>
     * @param tables      表名列表
     * @param totalTables 表总数
     * @return 标准合规得分 (0-100)
     */
    public BigDecimal calcStandardScore(List<String> tables, int totalTables) {
        if (tables == null || tables.isEmpty() || totalTables == 0) {
            return BigDecimal.valueOf(80);
        }

        // [Phase2] 先执行落标合规检查，刷新 IS_COMPLIANT 字段
        complianceChecker.checkAndUpdateStandardCompliance(tables);

        int boundTables = dataStandardBindingDao.countTablesWithActiveBinding(tables);
        int compliantBindings = dataStandardBindingDao.countCompliantBindingsByTables(tables);
        int totalBindings = dataStandardBindingDao.countTotalBindingsByTables(tables);

        double bindingRate = (double) boundTables / totalTables * 60.0;
        double complianceRate = totalBindings > 0 ? (double) compliantBindings / totalBindings * 40.0 : 0;

        double score;
        if (totalBindings > 0 && compliantBindings > 0) {
            score = bindingRate + complianceRate;
        } else {
            score = (double) boundTables / totalTables * 100.0;
        }

        log.debug("[GovernanceScore] STANDARD: boundTables={}, compliant={}/{}, score={}",
                  boundTables, compliantBindings, totalBindings, score);
        return BigDecimal.valueOf(Math.max(0, Math.min(100, Math.round(score))));
    }

    /**
     * 分类分级得分 — 接入 CLASSIFICATION_SCAN_RESULT
     * <p>公式：fieldCoverage(70%) + levelCompleteness(30%)</p>
     * <ul>
     *   <li>fieldCoverage = classifiedFields/totalExtraFields × 70（分母以扫描数据为准）</li>
     *   <li>levelCompleteness = highLevelFields/classifiedFields × 30</li>
     * </ul>
     * <p>注：totalFields 以分类扫描实际涉及的总字段数为分母，
     * 而非 ALL_TAB_COLUMNS（避免跨 Schema 权限问题）。若无扫描数据，默认满分。</p>
     * @param tables      表名列表
     * @param totalTables 表总数
     * @return 分类分级得分 (0-100)
     */
    public BigDecimal calcClassifyScore(List<String> tables, int totalTables) {
        if (tables == null || tables.isEmpty() || totalTables == 0) {
            return BigDecimal.valueOf(85);
        }

        int classifiedFields = classificationScanResultDao.countClassifiedFieldsByTables(tables);
        int highLevelFields = classificationScanResultDao.countHighLevelFieldsByTables(tables);

        // 无扫描数据时默认满分（未扫描=无敏感数据=已覆盖）
        if (classifiedFields == 0 && highLevelFields == 0) {
            log.debug("[GovernanceScore] CLASSIFY: no scan data, default 100");
            return BigDecimal.valueOf(100);
        }

        // 分母使用 totalTables × 近似字段数（5个/表）或直接使用 classifiedFields
        int estimatedTotal = Math.max(classifiedFields, totalTables * 3);
        double fieldCoverage = (double) classifiedFields / estimatedTotal * 70.0;
        double levelCompleteness = classifiedFields > 0
            ? (double) highLevelFields / classifiedFields * 30.0 : 0;

        double score = fieldCoverage + levelCompleteness;
        log.debug("[GovernanceScore] CLASSIFY: classified={}, highLevel={}/{}, score={}",
                  classifiedFields, highLevelFields, classifiedFields, score);
        return BigDecimal.valueOf(Math.max(0, Math.min(100, Math.round(score))));
    }

    /**
     * 资产完整度得分 — 接入 DG_TABLE_BUSINESS_META
     * <p>公式：completeMetaTables/totalTables × 100</p>
     * <ul>
     *   <li>必填字段：BUSINESS_NAME、DOMAIN_ID、OWNER_DEPT、DESCRIPTION(≥10字)</li>
     * </ul>
     * @param tables      表名列表
     * @param totalTables 表总数
     * @return 资产完整度得分 (0-100)
     */
    public BigDecimal calcAssetScore(List<String> tables, int totalTables) {
        if (tables == null || tables.isEmpty() || totalTables == 0) {
            return BigDecimal.valueOf(65);
        }

        int completeTables = tableBusinessMetaDao.countTablesWithCompleteMeta(tables);

        double score = (double) completeTables / totalTables * 100.0;
        log.debug("[GovernanceScore] ASSET: complete={}/{}, score={}",
                  completeTables, totalTables, score);
        return BigDecimal.valueOf(Math.max(0, Math.min(100, Math.round(score))));
    }

    /**
     * 变更健康度得分 — 接入 TABLE_CHANGE_LOG
     * <p>公式：abnormalRate(60%) + stabilityScore(40%)</p>
     * <ul>
     *   <li>abnormalRate(反向) = max(0, 1 - unconfirmed/totalChanges) × 60</li>
     *   <li>stabilityScore = stableTables/totalTables × 40</li>
     *   <li>stableTables = totalTables - tablesWithRecentChanges</li>
     * </ul>
     * @param tables      表名列表
     * @param totalTables 表总数
     * @return 变更健康度得分 (0-100)
     */
    public BigDecimal calcChangeScore(List<String> tables, int totalTables) {
        if (tables == null || tables.isEmpty() || totalTables == 0) {
            return BigDecimal.valueOf(78);
        }

        // 统计周期：30天
        int changeDays = 30;
        int totalChanges = schemaMonitorDao.countChangesByTables(tables, changeDays);
        int unconfirmedChanges = schemaMonitorDao.countUnconfirmedChangesByTables(tables, changeDays);
        int tablesWithChanges = schemaMonitorDao.countTablesWithRecentChanges(tables, changeDays);
        int stableTables = totalTables - tablesWithChanges;

        double abnormalRate = totalChanges > 0
            ? Math.max(0, 1.0 - (double) unconfirmedChanges / totalChanges) * 60.0
            : 60.0; // 无变更记录视为无异常
        double stabilityScore = (double) stableTables / totalTables * 40.0;

        double score = abnormalRate + stabilityScore;
        log.debug("[GovernanceScore] CHANGE: changes={}, unconfirmed={}, stable={}/{}, score={}",
                  totalChanges, unconfirmedChanges, stableTables, totalTables, score);
        return BigDecimal.valueOf(Math.max(0, Math.min(100, Math.round(score))));
    }
}
