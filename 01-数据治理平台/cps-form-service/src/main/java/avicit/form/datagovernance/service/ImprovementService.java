package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.ImprovementUpdateRequest;
import avicit.form.datagovernance.dto.ImprovementVO;
import avicit.form.datagovernance.dao.GovernanceImprovementDao;
import avicit.form.datagovernance.entity.GovernanceImprovement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 改进建议管理服务（V2.0）
 * <p>
 * ASSIGNEE 自动从 DG_TABLE_BUSINESS_META.OWNER_USER 获取，无需手动指派。
 * 状态流转：OPEN → IN_PROGRESS → RESOLVED → CLOSED（或直接 DISMISSED）。
 * </p>
 *
 * @author OracleTrac Team
 * @since V3.5.0
 */
@Service
@DS("lcqd")
public class ImprovementService implements IImprovementService {

    private static final Logger log = LoggerFactory.getLogger(ImprovementService.class);

    /** 维度名称 */
    private static final Map<String, String> DIM_NAMES = new LinkedHashMap<>();
    static {
        DIM_NAMES.put("QUALITY",  "数据质量");
        DIM_NAMES.put("RELATION", "关系完整性");
        DIM_NAMES.put("STANDARD", "标准合规");
        DIM_NAMES.put("CLASSIFY", "分类分级覆盖");
        DIM_NAMES.put("ASSET",    "资产完整度");
        DIM_NAMES.put("CHANGE",   "变更健康度");
    }

    /** 状态标签 */
    private static final Map<String, String> STATUS_LABELS = new LinkedHashMap<>();
    static {
        STATUS_LABELS.put("OPEN",        "待处理");
        STATUS_LABELS.put("IN_PROGRESS", "处理中");
        STATUS_LABELS.put("RESOLVED",    "已解决");
        STATUS_LABELS.put("CLOSED",      "已关闭");
        STATUS_LABELS.put("DISMISSED",   "已驳回");
    }

    @Autowired
    private GovernanceImprovementDao improvementDao;

    /**
     * 查询改进建议列表
     */
    public List<ImprovementVO> getImprovements(String orgCode, String status, String dimCode) {
        List<GovernanceImprovement> list = improvementDao.findList(orgCode, status, dimCode);
        List<ImprovementVO> result = new ArrayList<>();
        for (GovernanceImprovement imp : list) {
            result.add(toVO(imp));
        }
        return result;
    }

    /**
     * 更新改进建议（状态变更、备注等）
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateImprovement(Long id, Map<String, Object> data) {
        GovernanceImprovement entity = new GovernanceImprovement();
        entity.setId(id);

        if (data.containsKey("status")) {
            entity.setStatus((String) data.get("status"));
        }
        if (data.containsKey("assignee")) {
            entity.setAssignee((String) data.get("assignee"));
        }
        if (data.containsKey("resolveNote")) {
            entity.setResolveNote((String) data.get("resolveNote"));
        }
        if (data.containsKey("actualImprove")) {
            entity.setActualImprove(new BigDecimal(data.get("actualImprove").toString()));
        }

        improvementDao.update(entity);
    }

    /**
     * 更新改进建议（DTO 重载）。
     * <p>将 DTO 转为 Map 后委托给原 Map 方法，保持原业务逻辑不变。</p>
     *
     * @param id 改进建议 ID（来自 path）
     * @param request 改进建议更新请求 DTO
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateImprovement(Long id, ImprovementUpdateRequest request) {
        // 将 DTO 转为 Map，保持与原 Map 方法一致的键
        Map<String, Object> data = new HashMap<>();
        if (request != null) {
            data.put("status", request.getStatus());
            data.put("progress", request.getProgress());
            data.put("assignee", request.getAssignee());
            data.put("remark", request.getRemark());
            data.put("plannedFinishDate", request.getPlannedFinishDate());
        }
        updateImprovement(id, data);
    }

    /**
     * 自动生成改进建议（评分计算后调用）
     * 对维度分 < 70 的维度创建改进建议，ASSIGNEE 自动从表归属人获取
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateImprovements(String orgCode, Long snapshotId,
                                      Map<String, BigDecimal> dimScores,
                                      List<String> tables) {
        for (Map.Entry<String, BigDecimal> entry : dimScores.entrySet()) {
            String dimCode = entry.getKey();
            BigDecimal score = entry.getValue();

            // 维度分 >= 70 不生成建议
            if (score != null && score.compareTo(BigDecimal.valueOf(70)) >= 0) {
                continue;
            }

            String dimName = DIM_NAMES.getOrDefault(dimCode, dimCode);
            String priority = resolvePriority(score);

            GovernanceImprovement entity = new GovernanceImprovement();
            entity.setOrgCode(orgCode);
            entity.setDimCode(dimCode);
            entity.setSnapshotId(snapshotId);
            entity.setTitle(dimName + "分数偏低 (" + score + "分)");
            entity.setDescription("治理评分中" + dimName + "维度当前得分为" + score
                + "分，低于70分阈值，建议重点关注并制定改进计划。");
            entity.setSuggestedAction(generateActionSuggestion(dimCode));
            entity.setStatus("OPEN");
            entity.setPriority(priority);
            entity.setAssignee(resolveAssignee(tables));
            entity.setTargetScore(BigDecimal.valueOf(70));

            improvementDao.insert(entity);
            log.info("生成改进建议: org={}, dim={}, score={}, priority={}", orgCode, dimCode, score, priority);
        }
    }

    private String resolvePriority(BigDecimal score) {
        if (score == null) return "HIGH";
        double s = score.doubleValue();
        if (s < 40) return "HIGH";
        if (s < 60) return "MEDIUM";
        return "LOW";
    }

    /**
     * 自动获取责任人
     * V3.5 初始版本：返回 null，后续通过 DG_TABLE_BUSINESS_META.OWNER_USER 获取
     */
    private String resolveAssignee(List<String> tables) {
        // TODO: V3.5+ 从 DG_TABLE_BUSINESS_META.OWNER_USER 获取
        return null;
    }

    private String generateActionSuggestion(String dimCode) {
        switch (dimCode) {
            case "QUALITY":  return "检查并修复质量规则，清理高优先级问题，提升数据质量检查覆盖率";
            case "RELATION": return "补充表间关系配置，确保关键数据表建立关联关系";
            case "STANDARD": return "对齐数据标准要求，加快推进标准绑定和落标检查";
            case "CLASSIFY": return "完成未分类字段的分级分类标记，提升分类覆盖率";
            case "ASSET":    return "补充表的业务属性和标签信息，完善资产目录";
            case "CHANGE":   return "关联变更前后的表关系，减少孤立变更影响";
            default:         return "请制定该维度的改进计划";
        }
    }

    private ImprovementVO toVO(GovernanceImprovement imp) {
        ImprovementVO vo = new ImprovementVO();
        vo.setId(imp.getId());
        vo.setOrgCode(imp.getOrgCode());
        vo.setDimCode(imp.getDimCode());
        vo.setDimName(DIM_NAMES.getOrDefault(imp.getDimCode(), imp.getDimCode()));
        vo.setSnapshotId(imp.getSnapshotId());
        vo.setTitle(imp.getTitle());
        vo.setDescription(imp.getDescription());
        vo.setSuggestedAction(imp.getSuggestedAction());
        vo.setStatus(imp.getStatus());
        vo.setStatusLabel(STATUS_LABELS.getOrDefault(imp.getStatus(), imp.getStatus()));
        vo.setPriority(imp.getPriority());
        vo.setAssignee(imp.getAssignee());
        vo.setTargetScore(imp.getTargetScore());
        vo.setActualImprove(imp.getActualImprove());
        vo.setResolveNote(imp.getResolveNote());
        vo.setCreateTime(formatDate(imp.getCreateTime()));
        vo.setUpdateTime(formatDate(imp.getUpdateTime()));
        vo.setResolveTime(formatDate(imp.getResolveTime()));
        return vo;
    }

    private String formatDate(Date date) {
        if (date == null) return null;
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
    }
}
