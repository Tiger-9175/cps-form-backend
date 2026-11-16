package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.DimensionScoreVO;
import avicit.form.datagovernance.dto.ScoreRankingVO;
import avicit.form.datagovernance.dto.ScoreSummaryVO;
import avicit.form.datagovernance.dto.ScoreTrendVO;
import avicit.form.datagovernance.dao.DataStandardBindingDao;
import avicit.form.datagovernance.dao.GovernanceScoreDao;
import avicit.form.datagovernance.dao.GovernanceScoreDetailDao;
import avicit.form.datagovernance.entity.GovernanceScoreDetail;
import avicit.form.datagovernance.entity.GovernanceScoreSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 治理评分 Facade（V3.6.0 拆分后）。
 * <p>
 * 作为统一入口，协调 DimensionScoreCalculator、StandardComplianceChecker、
 * WeightConfigManager、ImprovementSuggestionGenerator、DiagnosisAnalysisEngine
 * 五个领域子服务完成查询、计算、诊断全流程。Controller 只注入本 Facade。
 * </p>
 *
 * @author OracleTrac Team
 * @since V3.6.0（拆分为 Facade 模式）
 */
@Service
@DS("lcqd")
public class GovernanceScoreService implements IGovernanceScoreService {

    private static final Logger log = LoggerFactory.getLogger(GovernanceScoreService.class);

    /** 维度名称映射 */
    private static final Map<String, String> DIM_NAMES = new LinkedHashMap<>();
    static {
        DIM_NAMES.put("QUALITY",  "数据质量");
        DIM_NAMES.put("RELATION", "关系完整性");
        DIM_NAMES.put("STANDARD", "标准合规");
        DIM_NAMES.put("CLASSIFY", "分类分级覆盖");
        DIM_NAMES.put("ASSET",    "资产完整度");
        DIM_NAMES.put("CHANGE",   "变更健康度");
    }

    // ======================== 原有 DAO / Service 注入 ========================
    @Autowired
    private GovernanceScoreDao scoreDao;
    @Autowired
    private GovernanceScoreDetailDao detailDao;
    @Autowired
    private OrgRefService orgRefService;
    @Autowired
    private DataStandardBindingDao dataStandardBindingDao;

    // ======================== 拆分的子服务注入 ========================
    @Autowired
    private DimensionScoreCalculator scoreCalculator;
    @Autowired
    private WeightConfigManager weightConfigManager;
    @Autowired
    private ImprovementSuggestionGenerator improvementGenerator;
    @Autowired
    private DiagnosisAnalysisEngine diagnosisEngine;

    // ==================== 查询 ====================

    /**
     * 获取评分总览
     */
    public ScoreSummaryVO getSummary(String orgCode, String orgLevel) {
        GovernanceScoreSnapshot snapshot;
        if (orgCode == null) {
            snapshot = scoreDao.findLatestGlobal();
        } else {
            snapshot = scoreDao.findLatestByOrg(orgCode, orgLevel);
        }

        if (snapshot == null) {
            return null;
        }

        ScoreSummaryVO vo = new ScoreSummaryVO();
        vo.setSnapshotId(snapshot.getId());
        vo.setSnapshotDate(formatDate(snapshot.getSnapshotDate()));
        vo.setOrgCode(snapshot.getOrgCode());
        vo.setOrgName(snapshot.getOrgName());
        vo.setOrgLevel(snapshot.getOrgLevel());
        vo.setTotalScore(snapshot.getTotalScore());
        vo.setScoreGrade(snapshot.getScoreGrade());
        vo.setGradeColor(getGradeColor(snapshot.getScoreGrade()));

        // 较上期变化
        GovernanceScoreSnapshot previous = scoreDao.findPrevious(
            snapshot.getOrgCode() != null ? snapshot.getOrgCode() : "",
            snapshot.getOrgLevel() != null ? snapshot.getOrgLevel() : "GLOBAL");
        if (previous != null && previous.getTotalScore() != null) {
            vo.setChangeFromLast(snapshot.getTotalScore().subtract(previous.getTotalScore()));
        }

        // 维度明细
        List<DimensionScoreVO> dims = new ArrayList<>();
        dims.add(new DimensionScoreVO("QUALITY",  "数据质量",     snapshot.getDimQuality(),  25));
        dims.add(new DimensionScoreVO("RELATION", "关系完整性",   snapshot.getDimRelation(), 20));
        dims.add(new DimensionScoreVO("STANDARD", "标准合规",     snapshot.getDimStandard(), 20));
        dims.add(new DimensionScoreVO("CLASSIFY", "分类分级覆盖", snapshot.getDimClassify(), 15));
        dims.add(new DimensionScoreVO("ASSET",    "资产完整度",   snapshot.getDimAsset(),    10));
        dims.add(new DimensionScoreVO("CHANGE",   "变更健康度",   snapshot.getDimChange(),   10));
        vo.setDimensions(dims);

        vo.setImprovementCount(snapshot.getImprovementTotal());
        vo.setImprovementOpen(snapshot.getImprovementTotal() != null
            ? snapshot.getImprovementTotal() - (snapshot.getImprovementDone() != null ? snapshot.getImprovementDone() : 0)
            : 0);

        return vo;
    }

    /**
     * 获取组织排名
     */
    public Map<String, Object> getRanking(String orgLevel, String parentOrgCode) {
        List<Map<String, Object>> ranking = scoreDao.findRanking(orgLevel, parentOrgCode);
        List<Map<String, Object>> prevRanking = scoreDao.findPrevRanking(orgLevel, parentOrgCode);

        // 构建上期分数索引
        Map<String, BigDecimal> prevScoreMap = new HashMap<>();
        if (prevRanking != null) {
            for (Map<String, Object> r : prevRanking) {
                String code = (String) r.get("orgCode");
                BigDecimal score = asDecimal(r.get("score"));
                if (code != null) prevScoreMap.put(code, score);
            }
        }

        // 计算排名
        List<ScoreRankingVO> rankings = new ArrayList<>();
        for (int i = 0; i < ranking.size(); i++) {
            Map<String, Object> r = ranking.get(i);
            ScoreRankingVO vo = new ScoreRankingVO();
            vo.setRank(i + 1);
            vo.setOrgCode((String) r.get("orgCode"));
            vo.setOrgName((String) r.get("orgName"));
            vo.setOrgPath((String) r.get("orgPath"));
            vo.setScore(asDecimal(r.get("score")));
            vo.setGrade((String) r.get("grade"));
            vo.setTableCount(asInt(r.get("tableCount")));

            // 上期排名
            if (prevScoreMap.containsKey(vo.getOrgCode())) {
                int prevRank = 1;
                for (Map<String, Object> pr : prevRanking) {
                    BigDecimal ps = asDecimal(pr.get("score"));
                    if (ps != null && vo.getScore() != null && vo.getScore().compareTo(ps) < 0) {
                        prevRank++;
                    }
                }
                vo.setPrevRank(prevRank);
            }
            rankings.add(vo);
        }

        // 计算平均值和中位数
        BigDecimal avgScore = rankings.isEmpty() ? BigDecimal.ZERO
            : rankings.stream().map(ScoreRankingVO::getScore)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(rankings.size()), 2, RoundingMode.HALF_UP);

        Map<String, Object> result = new HashMap<>();
        result.put("rankings", rankings);
        result.put("avgScore", avgScore);
        result.put("orgLevel", orgLevel);
        if (parentOrgCode != null && !parentOrgCode.isEmpty()) {
            result.put("parentOrgCode", parentOrgCode);
            result.put("parentOrgName", orgRefService.getOrgName(parentOrgCode));
        }
        return result;
    }

    /**
     * 获取评分趋势
     */
    public Map<String, Object> getTrend(String orgCode, String orgLevel, String snapshotType, int weeks) {
        List<GovernanceScoreSnapshot> list = scoreDao.findTrend(orgCode, orgLevel, snapshotType, weeks);

        List<ScoreTrendVO> trend = new ArrayList<>();
        for (GovernanceScoreSnapshot s : list) {
            ScoreTrendVO vo = new ScoreTrendVO();
            vo.setDate(formatDate(s.getSnapshotDate()));
            vo.setTotalScore(s.getTotalScore());
            vo.setGrade(s.getScoreGrade());

            Map<String, BigDecimal> dims = new LinkedHashMap<>();
            dims.put("QUALITY",  s.getDimQuality());
            dims.put("RELATION", s.getDimRelation());
            dims.put("STANDARD", s.getDimStandard());
            dims.put("CLASSIFY", s.getDimClassify());
            dims.put("ASSET",    s.getDimAsset());
            dims.put("CHANGE",   s.getDimChange());
            vo.setDims(dims);
            trend.add(vo);
        }

        // 倒序（最早→最新）
        Collections.reverse(trend);

        Map<String, Object> result = new HashMap<>();
        result.put("orgCode", orgCode);
        result.put("orgName", orgRefService.getOrgName(orgCode));
        result.put("orgLevel", orgLevel);
        result.put("period", snapshotType);
        result.put("trend", trend);
        return result;
    }

    /**
     * 查询维度明细
     */
    public List<GovernanceScoreDetail> getDimensionDetail(Long snapshotId) {
        return detailDao.findBySnapshotId(snapshotId);
    }

    // ==================== 计算 ====================

    /**
     * 执行评分计算（全局或按组织层级）
     */
    public ScoreSummaryVO calculate(String orgType, String snapshotType) {
        // 获取归属表列表
        Map<String, List<String>> orgTables = resolveOrgTableMap(orgType);

        // 保存快照
        List<Map<String, Object>> detailBatch = new ArrayList<>();
        Long detailSeq = getDetailNextSeq(orgTables.size() * 6);

        for (Map.Entry<String, List<String>> entry : orgTables.entrySet()) {
            String orgCode = entry.getKey();
            List<String> tables = entry.getValue();

            // 计算6维度得分（委托子服务）
            Map<String, BigDecimal> dimScores = scoreCalculator.calculate6Dimensions(tables);

            // 加权总分（Phase3: 使用动态权重配置）
            Map<String, Integer> weightConfig = weightConfigManager.getWeightConfig();
            BigDecimal totalScore = BigDecimal.ZERO;
            for (Map.Entry<String, Integer> w : weightConfig.entrySet()) {
                BigDecimal ds = dimScores.getOrDefault(w.getKey(), BigDecimal.ZERO);
                totalScore = totalScore.add(
                    ds.multiply(BigDecimal.valueOf(w.getValue())).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
            }

            String grade = resolveGrade(totalScore);
            String orgName = orgRefService.getOrgName(orgCode);
            String orgPath = orgRefService.getOrgPath(orgCode);
            String orgLevel = getLevelForType(orgType);

            // 插入快照
            Map<String, Object> snapshotParams = buildSnapshotParams(
                orgCode, orgName, orgLevel, orgPath, totalScore, grade, dimScores,
                snapshotType, tables.size());
            scoreDao.insertSnapshot(snapshotParams);
            Long snapshotId = (Long) snapshotParams.get("id");

            // [Phase2] 自动生成改进建议（委托子服务）
            improvementGenerator.generateImprovementSuggestions(snapshotId, orgCode, dimScores);

            // 准备维度明细（Phase3: 使用动态权重配置）
            for (Map.Entry<String, Integer> w : weightConfig.entrySet()) {
                String dimCode = w.getKey();
                BigDecimal dimScore = dimScores.getOrDefault(dimCode, BigDecimal.ZERO);
                Map<String, Object> detailParam = new HashMap<>();
                detailParam.put("id", detailSeq++);
                detailParam.put("snapshotId", snapshotId);
                detailParam.put("dimCode", dimCode);
                detailParam.put("dimScore", dimScore);
                detailParam.put("dimWeight", BigDecimal.valueOf(w.getValue()));
                detailParam.put("metricJson", null);
                detailParam.put("issueJson", null);
                detailParam.put("suggestion", dimScore.compareTo(BigDecimal.valueOf(70)) < 0
                    ? DIM_NAMES.get(dimCode) + "分数偏低，建议重点关注" : null);
                detailBatch.add(detailParam);
            }
        }

        // 批量插入维度明细
        if (!detailBatch.isEmpty()) {
            detailDao.insertDetails(detailBatch);
        }

        // 返回总览
        return getSummary(null, null);
    }

    // ==================== 委托方法（转发到子服务） ====================

    /**
     * 获取当前生效的权重配置（委托 WeightConfigManager）。
     */
    public Map<String, Integer> getWeightConfig() {
        return weightConfigManager.getWeightConfig();
    }

    /**
     * 更新权重配置并持久化（委托 WeightConfigManager）。
     */
    public void updateWeightConfig(Map<String, Integer> weights) {
        weightConfigManager.updateWeightConfig(weights);
    }

    /**
     * 治理智能诊断（委托 DiagnosisAnalysisEngine）。
     */
    public Map<String, Object> diagnose(String orgCode, String orgLevel) {
        return diagnosisEngine.diagnose(orgCode, orgLevel);
    }

    /**
     * 归因分析（委托 DiagnosisAnalysisEngine）。
     */
    public Map<String, Object> getRootCause(String orgCode, String orgLevel, String dimCode) {
        return diagnosisEngine.getRootCause(orgCode, orgLevel, dimCode);
    }

    // ==================== 辅助 ====================

    /**
     * 确定评分等级
     */
    String resolveGrade(BigDecimal totalScore) {
        if (totalScore == null) return "E";
        double s = totalScore.doubleValue();
        if (s >= 90) return "A";
        if (s >= 75) return "B";
        if (s >= 60) return "C";
        if (s >= 40) return "D";
        return "E";
    }

    /**
     * 按组织类型解析表归属映射 — 接入 DG_TABLE_BUSINESS_META.OWNER_DEPT
     * <p>数据流：DG_TABLE_BUSINESS_META.OWNER_DEPT → V_HR_ORG_REF → orgCode</p>
     * <ul>
     *   <li>orgType=null → 全局（所有表归入同一组）</li>
     *   <li>orgType=DEPT → 按 OWNER_DEPT 分组，关联 V_HR_ORG_REF 取部门编码</li>
     * </ul>
     * @param orgType 组织类型（GLOBAL/DEPT）
     * @return {orgCode → [tableName, ...]} 映射
     */
    private Map<String, List<String>> resolveOrgTableMap(String orgType) {
        Map<String, List<String>> map = new LinkedHashMap<>();

        // 查询所有有 OWNER_DEPT 的表
        List<Map<String, Object>> tableOrgList = scoreDao.findTableOrgMapping();
        if (tableOrgList == null) {
            tableOrgList = new ArrayList<>();
        }

        if (orgType == null) {
            // 全局：所有表归入一个组
            List<String> allTables = tableOrgList.stream()
                .map(r -> r.get("TABLE_NAME") != null ? r.get("TABLE_NAME").toString() : null)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
            map.put("GLOBAL", allTables);
        } else {
            // 按 OWNER_DEPT 分组
            Map<String, List<String>> deptGroups = new LinkedHashMap<>();
            for (Map<String, Object> row : tableOrgList) {
                String tableName = row.get("TABLE_NAME") != null
                    ? row.get("TABLE_NAME").toString() : null;
                String ownerDept = row.get("OWNER_DEPT") != null
                    ? row.get("OWNER_DEPT").toString() : null;

                if (tableName == null) continue;
                String groupKey = ownerDept != null ? ownerDept : "UNASSIGNED";
                deptGroups.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(tableName);
            }

            // 将部门编码映射到组织层级（通过 OrgRefService）
            for (Map.Entry<String, List<String>> entry : deptGroups.entrySet()) {
                String deptKey = entry.getKey();
                List<String> deptTables = entry.getValue();

                if ("UNASSIGNED".equals(deptKey)) {
                    map.put("UNASSIGNED", deptTables);
                } else {
                    // 尝试通过 OrgRefService 解析组织路径
                    String orgPath = orgRefService.getOrgPath(deptKey);
                    if (orgPath != null && !orgPath.isEmpty()) {
                        map.put(deptKey, deptTables);
                    } else {
                        // 降级：直接用 OWNER_DEPT 作为组织编码
                        map.put(deptKey, deptTables);
                    }
                }
            }
        }

        log.info("[GovernanceScore] resolveOrgTableMap: orgType={}, groups={}, totalTables={}",
                 orgType, map.size(),
                 map.values().stream().mapToInt(List::size).sum());
        return map;
    }

    private String getLevelForType(String orgType) {
        if (orgType == null) return "GLOBAL";
        return orgType;
    }

    private Map<String, Object> buildSnapshotParams(String orgCode, String orgName, String orgLevel,
                                                      String orgPath, BigDecimal totalScore, String grade,
                                                      Map<String, BigDecimal> dimScores,
                                                      String snapshotType, int tableCount) {
        Map<String, Object> params = new HashMap<>();
        params.put("snapshotDate", new Date());
        params.put("snapshotType", snapshotType);
        params.put("orgCode", orgCode);
        params.put("orgName", orgName);
        params.put("orgLevel", orgLevel);
        params.put("orgPath", orgPath);
        params.put("totalScore", totalScore);
        params.put("scoreGrade", grade);
        params.put("dimQuality",   dimScores.getOrDefault("QUALITY",  BigDecimal.ZERO));
        params.put("dimRelation",  dimScores.getOrDefault("RELATION", BigDecimal.ZERO));
        params.put("dimStandard",  dimScores.getOrDefault("STANDARD", BigDecimal.ZERO));
        params.put("dimClassify",  dimScores.getOrDefault("CLASSIFY", BigDecimal.ZERO));
        params.put("dimAsset",     dimScores.getOrDefault("ASSET",    BigDecimal.ZERO));
        params.put("dimChange",    dimScores.getOrDefault("CHANGE",   BigDecimal.ZERO));
        params.put("qualityOpenCnt",   0);
        params.put("tableTotalCnt",    tableCount);
        params.put("tableCoveredCnt",  0);
        params.put("fieldClassifyCnt", 0);
        params.put("fieldTotalCnt",    0);
        params.put("improvementTotal", 0);
        params.put("improvementDone",  0);
        return params;
    }

    private Long getDetailNextSeq(int count) {
        return System.currentTimeMillis();
    }

    private String getGradeColor(String grade) {
        switch (grade) {
            case "A": return "#52c41a";
            case "B": return "#1890ff";
            case "C": return "#faad14";
            case "D": return "#fa8c16";
            case "E": return "#ff4d4f";
            default:  return "#bfbfbf";
        }
    }

    private String formatDate(Date date) {
        if (date == null) return null;
        return new SimpleDateFormat("yyyy-MM-dd").format(date);
    }

    private BigDecimal asDecimal(Object val) {
        if (val == null) return null;
        if (val instanceof BigDecimal) return (BigDecimal) val;
        return new BigDecimal(val.toString());
    }

    private Integer asInt(Object val) {
        if (val == null) return 0;
        if (val instanceof Integer) return (Integer) val;
        return Integer.parseInt(val.toString());
    }
}
