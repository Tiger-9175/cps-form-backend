package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.GovernanceImprovementDao;
import avicit.form.datagovernance.entity.GovernanceImprovement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 改进建议自动生成。
 * <p>
 * 从 GovernanceScoreService 拆分而来，负责根据各维度得分自动生成改进建议，
 * 写入 GOVERNANCE_IMPROVEMENT 表。
 * </p>
 *
 * @author OracleTrac Team
 * @since V3.6.0（拆分自 GovernanceScoreService）
 */
@Service
@DS("lcqd")
public class ImprovementSuggestionGenerator {

    private static final Logger log = LoggerFactory.getLogger(ImprovementSuggestionGenerator.class);

    @Autowired
    private GovernanceImprovementDao improvementDao;

    /**
     * [Phase2] 根据维度得分自动生成改进建议，写入 GOVERNANCE_IMPROVEMENT 表。
     * 低于70分的维度生成一条建议，优先级按得分分级。
     *
     * @param snapshotId 快照ID
     * @param orgCode    组织编码
     * @param dimScores  维度得分映射
     */
    public void generateImprovementSuggestions(Long snapshotId, String orgCode,
                                                Map<String, BigDecimal> dimScores) {
        if (snapshotId == null || dimScores == null || dimScores.isEmpty()) return;

        List<GovernanceImprovement> suggestions = new ArrayList<>();

        for (Map.Entry<String, BigDecimal> entry : dimScores.entrySet()) {
            String dimCode = entry.getKey();
            double score = entry.getValue().doubleValue();
            if (score >= 70) continue;

            Map<String, String> s = buildSuggestion(dimCode, score);
            if (s == null) continue;

            GovernanceImprovement entity = new GovernanceImprovement();
            entity.setOrgCode(orgCode);
            entity.setDimCode(dimCode);
            entity.setSnapshotId(snapshotId);
            entity.setTitle(s.get("title"));
            entity.setDescription(s.get("description"));
            entity.setSuggestedAction(s.get("action"));
            entity.setStatus("OPEN");
            entity.setPriority(score < 40 ? "HIGH" : score < 55 ? "MEDIUM" : "LOW");
            entity.setAssignee(null);
            entity.setTargetScore(BigDecimal.valueOf(Math.min(100, score + 15)));
            suggestions.add(entity);
        }

        for (GovernanceImprovement entity : suggestions) {
            try {
                improvementDao.insert(entity);
            } catch (Exception e) {
                log.warn("[GovernanceScore] Failed insert improvement: title={}, err={}",
                         entity.getTitle(), e.getMessage());
            }
        }

        log.info("[GovernanceScore] Generated {} improvement suggestions for org={}, snapId={}",
                 suggestions.size(), orgCode, snapshotId);
    }

    private Map<String, String> buildSuggestion(String dimCode, double score) {
        Map<String, String> s = new HashMap<>();
        switch (dimCode) {
            case "QUALITY":
                s.put("title", "数据质量问题整改");
                s.put("description", "存在未解决的 OPEN 质量问题（得分" + (int)score + "），"
                    + "建议优先处理 HIGH 优先级问题并为核心表配置质量检查规则。");
                s.put("action", "在'质量管理>质量问题'中查看并闭环所有待处理问题");
                break;
            case "RELATION":
                s.put("title", "表关系完整度不足");
                s.put("description", "部分表缺少关系配置（得分" + (int)score + "），"
                    + "影响血缘追溯。建议通过关系发现自动检测并审批缺失关系。");
                s.put("action", "在'关系与血缘>关系发现'中自动发现并审批表关系");
                break;
            case "STANDARD":
                s.put("title", "数据标准落标率低");
                s.put("description", "字段标准绑定或合规率不足（得分" + (int)score + "），"
                    + "建议补充标准绑定并重新运行合规检查。");
                s.put("action", "在'数据标准>标准绑定'中批量绑定并检查合规");
                break;
            case "CLASSIFY":
                s.put("title", "分类分级覆盖不足");
                s.put("description", "字段敏感等级分级率偏低（得分" + (int)score + "），"
                    + "建议对存量表执行全量分类扫描。");
                s.put("action", "在'数据安全中心>分类分级管理'中触发全量扫描");
                break;
            case "ASSET":
                s.put("title", "资产元数据完整度低");
                s.put("description", "部分表缺少业务名称、所属域、归属部门、描述或标签（得分"
                    + (int)score + "），建议补全业务元数据。");
                s.put("action", "在'业务元数据>元数据维护'中补全缺失的元数据项");
                break;
            case "CHANGE":
                s.put("title", "表变更健康度偏低");
                s.put("description", "近30天存在未确认的表结构变更（得分" + (int)score + "），"
                    + "建议确认或驳回未处理记录并关注频繁变更表。");
                s.put("action", "在'变更管理>变更日志'中确认所有未确认的变更记录");
                break;
            default:
                return null;
        }
        return s;
    }
}
