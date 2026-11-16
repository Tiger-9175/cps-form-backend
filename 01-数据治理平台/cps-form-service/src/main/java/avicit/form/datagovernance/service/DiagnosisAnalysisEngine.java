package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.GovernanceScoreDao;
import avicit.form.datagovernance.dao.GovernanceScoreDetailDao;
import avicit.form.datagovernance.entity.GovernanceScoreDetail;
import avicit.form.datagovernance.entity.GovernanceScoreSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 智能诊断 + 归因分析引擎。
 * <p>
 * 从 GovernanceScoreService 拆分而来，负责治理智能诊断、
 * 归因分析及改进计划生成。
 * </p>
 *
 * @author OracleTrac Team
 * @since V3.6.0（拆分自 GovernanceScoreService）
 */
@Service
@DS("lcqd")
public class DiagnosisAnalysisEngine {

    private static final Logger log = LoggerFactory.getLogger(DiagnosisAnalysisEngine.class);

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

    @Autowired
    private GovernanceScoreDao scoreDao;
    @Autowired
    private GovernanceScoreDetailDao detailDao;

    /**
     * [Phase3] 治理智能诊断 — 对比当前与历史快照，识别降分维度、预警趋势和根因提示。
     *
     * <p>输出结构：</p>
     * <ul>
     *   <li><b>diagnosis</b> — 整体诊断结论（HEALTHY/BELOW_AVERAGE/CRITICAL/DECLINING）</li>
     *   <li><b>currentTotalScore</b> — 当前总分</li>
     *   <li><b>previousTotalScore</b> — 上期总分</li>
     *   <li><b>deltaTotalScore</b> — 总分变化（+/-）</li>
     *   <li><b>riskDimensions</b> — 需关注的低分维度 [{code, name, score, change, cause}]</li>
     *   <li><b>improvementPriority</b> — 改进优先级建议（维度名称列表，按紧急度排序）</li>
     *   <li><b>summary</b> — 一句话诊断摘要</li>
     * </ul>
     *
     * @param orgCode  组织编码
     * @param orgLevel 组织层级
     * @return 诊断报告
     */
    public Map<String, Object> diagnose(String orgCode, String orgLevel) {
        String code = orgCode != null ? orgCode : "";
        String level = orgLevel != null ? orgLevel : "GLOBAL";

        // 1. 获取当前快照
        GovernanceScoreSnapshot current = "GLOBAL".equals(level)
            ? scoreDao.findLatestGlobal() : scoreDao.findLatestByOrg(code, level);
        if (current == null) {
            return kv("diagnosis", "NO_DATA", "summary", "尚未生成评分快照，请先执行评分计算");
        }

        // 2. 获取上期快照
        GovernanceScoreSnapshot previous = scoreDao.findPrevious(code, level);

        // 3. 获取当前维度详情
        List<GovernanceScoreDetail> details = detailDao.findBySnapshotId(current.getId());
        Map<String, GovernanceScoreDetail> detailMap = new LinkedHashMap<>();
        if (details != null) {
            for (GovernanceScoreDetail d : details) {
                detailMap.put(d.getDimCode(), d);
            }
        }

        // 4. 获取上期维度详情（用于计算变化量）
        Map<String, BigDecimal> prevScores = new LinkedHashMap<>();
        if (previous != null) {
            List<GovernanceScoreDetail> prevDetails = detailDao.findBySnapshotId(previous.getId());
            if (prevDetails != null) {
                for (GovernanceScoreDetail d : prevDetails) {
                    prevScores.put(d.getDimCode(), d.getDimScore());
                }
            }
        }

        // 5. 计算总分变化
        BigDecimal currentTotal = current.getTotalScore();
        BigDecimal previousTotal = previous != null ? previous.getTotalScore() : null;
        BigDecimal deltaTotal = previousTotal != null
            ? currentTotal.subtract(previousTotal) : BigDecimal.ZERO;

        // 6. 识别风险维度（得分<60 或 降幅>5分）
        List<Map<String, Object>> riskDimensions = new ArrayList<>();
        List<String> improvementPriority = new ArrayList<>();
        Map<String, BigDecimal> changeMap = new LinkedHashMap<>();

        for (Map.Entry<String, GovernanceScoreDetail> entry : detailMap.entrySet()) {
            String dimCode = entry.getKey();
            GovernanceScoreDetail dim = entry.getValue();
            BigDecimal curScore = dim.getDimScore();
            BigDecimal prevScore = prevScores.getOrDefault(dimCode, curScore);
            BigDecimal change = curScore.subtract(prevScore);

            changeMap.put(dimCode, change);

            if (curScore.doubleValue() < 60 || change.doubleValue() < -5) {
                Map<String, Object> risk = new LinkedHashMap<>();
                risk.put("code", dimCode);
                risk.put("name", dimLabel(dimCode));
                risk.put("score", curScore);
                risk.put("change", change);
                String cause = analyzeDeclineCause(dimCode, change.doubleValue(), curScore.doubleValue());
                risk.put("cause", cause);
                riskDimensions.add(risk);

                // 按 (得分低 + 降幅大) 排序改进优先级
                double urgency = (100 - curScore.doubleValue()) + Math.abs(change.doubleValue()) * 2;
                improvementPriority.add(dimCode);
            }
        }

        // 7. 按紧急度排序改进优先级
        improvementPriority.sort((a, b) -> {
            BigDecimal sa = detailMap.get(a).getDimScore();
            BigDecimal sb = detailMap.get(b).getDimScore();
            BigDecimal ca = changeMap.getOrDefault(a, BigDecimal.ZERO);
            BigDecimal cb = changeMap.getOrDefault(b, BigDecimal.ZERO);
            double ua = (100 - sa.doubleValue()) + Math.abs(ca.doubleValue()) * 2;
            double ub = (100 - sb.doubleValue()) + Math.abs(cb.doubleValue()) * 2;
            return Double.compare(ub, ua);
        });

        // 8. 整体诊断结论
        String diagnosis;
        String summary;
        double score = currentTotal.doubleValue();
        long riskCount = riskDimensions.size();
        double delta = deltaTotal.doubleValue();

        if (score >= 85 && riskCount == 0 && delta >= 0) {
            diagnosis = "HEALTHY";
            summary = "数据治理状态良好，各维度得分均衡且稳定。";
        } else if (score >= 70 && riskCount <= 1) {
            diagnosis = "STABLE";
            summary = "治理评分总体稳定，" + improvementPriority.size() + " 个维度可进一步优化。";
        } else if (delta < -5) {
            diagnosis = "DECLINING";
            summary = "总分较上期下降 " + Math.abs((int)delta) + " 分，"
                     + riskCount + " 个维度需重点关注。建议优先改善："
                     + (improvementPriority.isEmpty() ? "—" : dimLabel(improvementPriority.get(0)));
        } else if (score < 55) {
            diagnosis = "CRITICAL";
            summary = "治理评分处于危险区间（" + (int)score + " 分），"
                     + riskCount + " 个维度急需改进。建议排查："
                     + (improvementPriority.isEmpty() ? "全维度" : dimLabel(improvementPriority.get(0)));
        } else {
            diagnosis = "BELOW_AVERAGE";
            summary = "治理评分偏低（" + (int)score + " 分），存在 " + riskCount + " 个需改进维度。";
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("diagnosis", diagnosis);
        report.put("summary", summary);
        report.put("currentTotalScore", currentTotal);
        report.put("previousTotalScore", previousTotal);
        report.put("deltaTotalScore", deltaTotal);
        report.put("riskDimensions", riskDimensions);
        report.put("improvementPriority", improvementPriority);

        log.info("[GovernanceScore] DIAGNOSE: org={}/{}, diagnosis={}, risks={}",
                 code, level, diagnosis, riskCount);

        return report;
    }

    /**
     * [Phase3] 分析维度降分原因。
     */
    private String analyzeDeclineCause(String dimCode, double change, double currentScore) {
        if (change < -5) {
            switch (dimCode) {
                case "QUALITY":  return "近期新增未解决的质量问题，或质量规则覆盖下降";
                case "RELATION": return "关系审批进度滞后，或存在新表未配置关系";
                case "STANDARD": return "标准绑定覆盖下降，或字段类型不匹配增多";
                case "CLASSIFY": return "分类分级扫描覆盖不足，或高等级字段占比下降";
                case "ASSET":    return "新增表未补充业务元数据（业务名/域/标签等）";
                case "CHANGE":   return "存在大量未确认的结构变更，或变更频率异常升高";
                default: return "该维度近期指标有所恶化";
            }
        }
        if (currentScore < 60) {
            switch (dimCode) {
                case "QUALITY":  return "质量问题处于高位，建议逐项梳理并闭环";
                case "RELATION": return "关系覆盖率严重不足，建议启动关系发现+人工审查";
                case "STANDARD": return "标准绑定和合规率双低，建议批量补充标准并重新检查";
                case "CLASSIFY": return "敏感数据分级滞后，建议执行全量扫描";
                case "ASSET":    return "多表缺少核心元数据，建议补全业务元数据";
                case "CHANGE":   return "变更管理疲弱，建议确认历史变更并规范化变更流程";
                default: return "该维度长期处于较低水平，建议系统性提升";
            }
        }
        return "维度得分在可接受范围内，保持关注即可";
    }

    public String dimLabel(String dimCode) {
        switch (dimCode) {
            case "QUALITY":  return "数据质量";
            case "RELATION": return "关系完整性";
            case "STANDARD": return "标准合规";
            case "CLASSIFY": return "分类分级";
            case "ASSET":    return "资产完整度";
            case "CHANGE":   return "变更健康度";
            default: return dimCode;
        }
    }

    /**
     * [Phase4] 归因分析 — 指定维度深钻到根因层（表级统计 + 改进方向）。
     *
     * <p>输出：{dimInfo, currentScore, rootCauses: [{type, detail, affectedTables, suggestedAction}], improvementPlan}</p>
     */
    public Map<String, Object> getRootCause(String orgCode, String orgLevel, String dimCode) {
        String code = orgCode != null ? orgCode : "";
        String level = orgLevel != null ? orgLevel : "GLOBAL";

        GovernanceScoreSnapshot current = "GLOBAL".equals(level)
            ? scoreDao.findLatestGlobal() : scoreDao.findLatestByOrg(code, level);
        if (current == null) {
            return kv("status", "NO_DATA", "summary", "尚未生成评分快照");
        }

        List<GovernanceScoreDetail> allDetails = detailDao.findBySnapshotId(current.getId());
        GovernanceScoreDetail detail = null;
        if (allDetails != null) {
            detail = allDetails.stream().filter(d -> dimCode.equals(d.getDimCode())).findFirst().orElse(null);
        }
        if (detail == null) {
            return kv("status", "NO_DETAIL", "summary", "未找到" + dimCode + "维度详情");
        }

        List<Map<String, Object>> rootCauses = buildRootCauseAnalysis(dimCode, detail);
        List<String> improvementPlan = buildImprovementPlan(dimCode, detail.getDimScore().doubleValue());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dimInfo", kv(
            "dimCode", dimCode,
            "dimName", dimLabel(dimCode),
            "currentScore", detail.getDimScore(),
            "dimWeight", detail.getDimWeight()
        ));
        result.put("rootCauses", rootCauses);
        result.put("improvementPlan", improvementPlan);
        result.put("grade", resolveGrade(detail.getDimScore()));

        log.info("[GovernanceScore] ROOT_CAUSE: dim={}, score={}, causes={}",
                 dimCode, detail.getDimScore(), rootCauses.size());
        return result;
    }

    /**
     * [Phase4] 构建维度根因分析列表。
     */
    private List<Map<String, Object>> buildRootCauseAnalysis(String dimCode, GovernanceScoreDetail detail) {
        List<Map<String, Object>> causes = new ArrayList<>();
        double score = detail.getDimScore().doubleValue();

        // 解析 issueJson 中的问题详情
        if (detail.getIssueJson() != null && !detail.getIssueJson().isEmpty()) {
            // issueJson 已有结构化问题数据，直接使用
            return causes;
        }

        // 构造通用根因
        if (score >= 90) {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("type", "HEALTHY");
            c.put("detail", dimLabel(dimCode) + "维度表现优秀，暂无根因问题");
            c.put("severity", "NONE");
            causes.add(c);
        } else if (score >= 70) {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("type", "OPTIMIZATION");
            c.put("detail", dimLabel(dimCode) + "维度基本达标，但存在进一步优化空间");
            c.put("severity", "LOW");
            causes.add(c);
        } else {
            causes.addAll(generateDeepRootCauses(dimCode, score));
        }

        return causes;
    }

    /**
     * [Phase4] 生成深度根因（得分<70 时）。
     */
    private List<Map<String, Object>> generateDeepRootCauses(String dimCode, double score) {
        List<Map<String, Object>> causes = new ArrayList<>();
        switch (dimCode) {
            case "QUALITY":
                causes.add(kv("type", "OPEN_ISSUES", "detail",
                    "存在未解决的数据质量问题，建议按优先级逐项闭环",
                    "severity", score < 50 ? "HIGH" : "MEDIUM"));
                causes.add(kv("type", "RULE_COVERAGE", "detail",
                    "质量规则覆盖率不足，建议为核心表补充质量检查规则",
                    "severity", "MEDIUM"));
                break;
            case "RELATION":
                causes.add(kv("type", "MISSING_RELATIONS", "detail",
                    "部分表缺少关系配置，影响血缘追溯和影响分析能力",
                    "severity", score < 50 ? "HIGH" : "MEDIUM"));
                causes.add(kv("type", "APPROVAL_BACKLOG", "detail",
                    "发现的关系尚未通过审核，建议加快人工审查流程",
                    "severity", "LOW"));
                break;
            case "STANDARD":
                causes.add(kv("type", "BINDING_GAP", "detail",
                    "字段标准绑定率偏低，建议优先绑定核心业务表的关键字段",
                    "severity", score < 50 ? "HIGH" : "MEDIUM"));
                causes.add(kv("type", "TYPE_MISMATCH", "detail",
                    "存在字段类型与标准定义不匹配的绑定，建议审核并修正",
                    "severity", "MEDIUM"));
                break;
            case "CLASSIFY":
                causes.add(kv("type", "SCAN_COVERAGE", "detail",
                    "分类分级扫描覆盖不足，建议对所有表执行全量扫描",
                    "severity", score < 50 ? "HIGH" : "MEDIUM"));
                causes.add(kv("type", "LEVEL_INCOMPLETE", "detail",
                    "高等级（4级+）字段占比不足，敏感数据可能未充分识别",
                    "severity", "MEDIUM"));
                break;
            case "ASSET":
                causes.add(kv("type", "METADATA_GAP", "detail",
                    "多表缺少业务名称、描述或标签，建议按业务域分批补全",
                    "severity", score < 50 ? "HIGH" : "MEDIUM"));
                causes.add(kv("type", "OWNER_DEPT_MISSING", "detail",
                    "部分表未关联归属部门，影响治理责任划分",
                    "severity", "LOW"));
                break;
            case "CHANGE":
                causes.add(kv("type", "UNCONFIRMED_CHANGES", "detail",
                    "存在未确认的表结构变更，建议逐一确认或驳回",
                    "severity", score < 50 ? "HIGH" : "MEDIUM"));
                causes.add(kv("type", "HIGH_CHURN", "detail",
                    "表结构变更频繁，建议关注变更热点表并评估稳定性",
                    "severity", "LOW"));
                break;
        }
        return causes;
    }

    /**
     * [Phase4] 构建改进行动计划（按优先级排序）。
     */
    private List<String> buildImprovementPlan(String dimCode, double score) {
        List<String> plan = new ArrayList<>();
        if (score >= 90) {
            plan.add("保持当前状态，定期巡检即可");
            return plan;
        }
        switch (dimCode) {
            case "QUALITY":
                plan.add("1) 导出 OPEN 状态问题清单，按 HIGH→MEDIUM→LOW 排序");
                plan.add("2) 在质量驾驶舱逐项处理并关闭问题");
                plan.add("3) 为核心表补充质量检查规则，提升规则覆盖率");
                break;
            case "RELATION":
                plan.add("1) 在关系发现模块触发自动扫描");
                plan.add("2) 对扫描结果进行人工审查审批");
                plan.add("3) 跟进关系覆盖率的提升节奏");
                break;
            case "STANDARD":
                plan.add("1) 在标准绑定页面对未绑定表执行批量绑定");
                plan.add("2) 运行合规检查，识别类型不匹配项");
                plan.add("3) 修正不兼容的绑定关系后重新检查");
                break;
            case "CLASSIFY":
                plan.add("1) 在分类分级管理发起全量扫描任务");
                plan.add("2) 审核扫描结果并确认分级");
                plan.add("3) 特别关注高敏感等级（4级+）字段完整性");
                break;
            case "ASSET":
                plan.add("1) 在元数据维护中筛选[缺少业务名称]的表");
                plan.add("2) 按业务域分组补全名称、域、描述、标签");
                plan.add("3) 确认表归属部门字段填充完整");
                break;
            case "CHANGE":
                plan.add("1) 在变更日志中筛选未确认记录");
                plan.add("2) 逐一确认或驳回变更记录");
                plan.add("3) 标记频繁变更表，纳入重点监控列表");
                break;
            default:
                plan.add("请参考维度得分详情进行针对性改进");
        }
        plan.add("预期目标: " + (int)Math.min(100, score + 15) + "分");
        return plan;
    }

    /**
     * 确定评分等级
     */
    private String resolveGrade(BigDecimal totalScore) {
        if (totalScore == null) return "E";
        double s = totalScore.doubleValue();
        if (s >= 90) return "A";
        if (s >= 75) return "B";
        if (s >= 60) return "C";
        if (s >= 40) return "D";
        return "E";
    }

    /**
     * Java 8 兼容的 Map 构造辅助（替代 Java 9+ 的 Map.of）。
     */
    private static Map<String, Object> kv(Object... keyValues) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            m.put((String) keyValues[i], keyValues[i + 1]);
        }
        return m;
    }
}
