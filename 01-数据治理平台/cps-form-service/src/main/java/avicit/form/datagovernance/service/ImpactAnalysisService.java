package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.ChangeImpactPredictionDao;
import avicit.form.datagovernance.entity.ChangeImpactPrediction;
import avicit.form.datagovernance.common.DataGovernanceConstants;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 变更影响分析领域服务
 * 负责字段变更影响预测、建议生成、预测审核及分页查询
 *
 * @author Data Governance Team
 */
@Service
@DS("lcqd")
public class ImpactAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(ImpactAnalysisService.class);

    private static final int BFS_MAX_DEPTH = 5;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    /**
     * 明细行 id 中聚合记录主键与明细下标的连接符。
     * 例：123_id2 表示"聚合记录 ID=123，IMPACT_DETAIL JSON 中第 3 条（index=2）"
     * 注意：不能用 '#" 等 URL 特殊字符（浏览器会把 # 之后的部分当 fragment 截断，
     * 导致 /predict-impact/9#0/review 实际请求变成 /predict-impact/9 → 404"接口不存在"）。
     */
    private static final String DETAIL_ID_SEP = "_idx";
    /** 明细行上记录的子状态 key（写入 IMPACT_DETAIL JSON） */
    private static final String DETAIL_STATUS_KEY = "_detailStatus";

    @Autowired
    private ChangeImpactPredictionDao changeImpactPredictionDao;

    @Autowired
    private ColumnLineageService lineageService;

    /**
     * 预测字段变更影响范围（基于BFS下游遍历）
     *
     * @param tableName  源表名
     * @param columnName 源字段名
     * @param changeType 变更类型：MODIFY_TYPE / DROP_COLUMN / RENAME_COLUMN
     * @return 包含 impactLevel/affectedTables/affectedFields/maxDepth/suggestion/affectedList 的结果 Map
     */
    public Map<String, Object> predictColumnChangeImpact(String tableName, String columnName, String changeType) {
        List<Map<String, Object>> downstream = lineageService.getFieldDownstream(tableName, columnName, BFS_MAX_DEPTH);
        int affectedCount = downstream == null ? 0 : downstream.size();
        int maxDepth = 0;
        int affectedTables = 0;
        Set<String> tableSet = new HashSet<>();
        if (downstream != null) {
            for (Map<String, Object> item : downstream) {
                int d = item.get(DataGovernanceConstants.DEPTH) != null
                        ? Integer.parseInt(String.valueOf(item.get(DataGovernanceConstants.DEPTH))) : 0;
                if (d > maxDepth) maxDepth = d;
                Object t = item.get(DataGovernanceConstants.TABLE_NAME);
                if (t != null) tableSet.add(String.valueOf(t));
                // 持久化预测结果
                ChangeImpactPrediction entity = new ChangeImpactPrediction();
                entity.setTargetTable(tableName);
                entity.setTargetColumn(columnName);
                entity.setChangeType(changeType);
                Object depthObj = item.get(DataGovernanceConstants.DEPTH);
                if (depthObj != null) {
                    entity.setMaxDepth(Integer.parseInt(String.valueOf(depthObj)));
                }
                changeImpactPredictionDao.insert(entity);
            }
        }
        affectedTables = tableSet.size();

        // 根据变更类型和影响范围判定风险等级
        String impactLevel;
        if (affectedCount >= 5 || "DROP_COLUMN".equals(changeType)) {
            impactLevel = "HIGH";
        } else if (affectedCount >= 2) {
            impactLevel = "MEDIUM";
        } else {
            impactLevel = "LOW";
        }

        // 生成建议
        String suggestion = generateSuggestion(changeType, affectedCount, affectedTables, maxDepth);

        Map<String, Object> result = new HashMap<>();
        result.put("impactLevel", impactLevel);
        result.put("affectedTables", affectedTables);
        result.put("affectedFields", affectedCount);
        result.put("maxDepth", maxDepth);
        result.put("suggestion", suggestion);
        result.put("affectedList", downstream != null ? downstream : new ArrayList<>());
        log.info("影响预测完成: table={}, column={}, changeType={}, impacts={}", tableName, columnName, changeType, affectedCount);
        return result;
    }

    /**
     * 根据变更类型生成处置建议
     */
    private String generateSuggestion(String changeType, int affectedFields, int affectedTables, int maxDepth) {
        StringBuilder sb = new StringBuilder();
        if ("DROP_COLUMN".equals(changeType)) {
            sb.append("删除字段将直接影响 ").append(affectedFields).append(" 个下游字段，涉及 ").append(affectedTables).append(" 张表，");
            sb.append("建议先迁移下游依赖再执行删除。");
        } else if ("RENAME_COLUMN".equals(changeType)) {
            sb.append("重命名字段将影响 ").append(affectedFields).append(" 个下游字段，涉及 ").append(affectedTables).append(" 张表，");
            sb.append("建议同步更新所有引用该字段的 ETL 任务、视图和 API。");
        } else {
            sb.append("类型变更将影响 ").append(affectedFields).append(" 个下游字段，涉及 ").append(affectedTables).append(" 张表，最大深度 ").append(maxDepth).append("，");
            sb.append("建议检查下游字段的数据类型兼容性。");
        }
        return sb.toString();
    }

    /**
     * 审核影响预测 —— 明细粒度。
     *
     * <p>为什么不能直接按聚合 ID 更新？
     * 前端"预测审批记录"列表由同一条聚合记录（一条目标字段变更）展开为 N 条受影响明细行，
     * 所有明细行原来共享同一个 id（即 CHANGE_IMPACT_PREDICTION.ID）。点击某一行的"批准"
     * 会执行 UPDATE ... STATUS=? WHERE ID=?，导致该聚合下 N 条明细同时被"批准"——
     * 这正是用户反馈的"多行同时被批准"根因。</p>
     *
     * <p>修复：明细 id 改为 {聚合ID}_idx{明细idx}（见 buildDetailRow）。本方法：
     *   1) 拆分 detailId → 聚合ID + 明细idx
     *   2) 读出 IMPACT_DETAIL JSON 列表，定位到 idx 对应子项，写入其子状态 _detailStatus
     *   3) 重新汇总聚合状态（全 APPROVED→APPROVED、全 REJECTED→REJECTED、有未审→PENDING、混合→CANCELLED，见 aggregateDetailStatus）
     *   4) 持久化更新 IMPACT_DETAIL + STATUS 两列
     *
     * @param detailId String 格式 "{聚合ID}_idx{明细idx}"；兼容旧的纯数字聚合ID（此时退化为整行更新，便于老数据）
     * @param status   String APPROVED / REJECTED
     */
    public void reviewPrediction(String detailId, String status) {
        if (detailId == null || detailId.trim().isEmpty()) {
            throw new IllegalArgumentException("审核ID不能为空");
        }
        String finalStatus = (status != null && !status.trim().isEmpty()) ? status.trim() : "REVIEWED";

        int sep = detailId.lastIndexOf(DETAIL_ID_SEP);
        // 旧接口兼容：纯数字聚合ID → 保持整行聚合级更新（不做JSON定位）
        if (sep <= 0) {
            Long predictionId;
            try {
                predictionId = Long.parseLong(detailId.trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("非法的审核ID: " + detailId);
            }
            changeImpactPredictionDao.updateStatus(predictionId, finalStatus);
            return;
        }

        // ===== 新接口：明细粒度 =====
        String predStr = detailId.substring(0, sep);
        String idxStr = detailId.substring(sep + DETAIL_ID_SEP.length());
        Long predictionId;
        int detailIndex;
        try {
            predictionId = Long.parseLong(predStr);
            detailIndex = Integer.parseInt(idxStr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("非法的明细ID格式: " + detailId);
        }

        ChangeImpactPrediction p = changeImpactPredictionDao.findById(predictionId);
        if (p == null) {
            throw new IllegalArgumentException("聚合预测记录不存在, id=" + predictionId);
        }

        String detailJson = p.getImpactDetail();
        List<Map<String, Object>> impacts = parseImpactDetailList(detailJson);
        // 处理"无明细、返回占位行"的场景：idx=0 对应占位，直接抬升聚合状态即可
        if (impacts.isEmpty()) {
            changeImpactPredictionDao.updateStatus(predictionId, finalStatus);
            return;
        }
        if (detailIndex < 0 || detailIndex >= impacts.size()) {
            throw new IllegalArgumentException("明细索引越界, detailId=" + detailId + ", size=" + impacts.size());
        }

        Map<String, Object> target = impacts.get(detailIndex);
        target.put(DETAIL_STATUS_KEY, finalStatus);
        // 写回 IMPACT_DETAIL
        try {
            changeImpactPredictionDao.updateImpactDetail(predictionId, OBJECT_MAPPER.writeValueAsString(impacts));
        } catch (Exception e) {
            throw new IllegalStateException("写回 IMPACT_DETAIL 失败, id=" + predictionId, e);
        }
        // 汇总聚合级状态
        String aggregatedStatus = aggregateDetailStatus(impacts, p.getStatus());
        // 只在状态真的变化时调用 updateStatus，减少无意义 UPDATE
        if (!aggregatedStatus.equals(p.getStatus())) {
            changeImpactPredictionDao.updateStatus(predictionId, aggregatedStatus);
        }
        log.info("明细粒度审核完成, detailId={}, detailStatus={}, aggregatedStatus={}", detailId, finalStatus, aggregatedStatus);
    }

    /**
     * 根据各明细的 _detailStatus 推导出聚合记录的整体 STATUS（必须满足 CK_CIP_STATUS 检查约束）。
     * - 仍存在未审核/待处理子项 → PENDING（聚合整体仍待处理）
     * - 全部明细 APPROVED → APPROVED
     * - 全部明细 REJECTED → REJECTED
     * - 已全部处理但混有批准+拒绝 → CANCELLED（结果混合，人为关闭，不再作为有效待办）
     */
    private String aggregateDetailStatus(List<Map<String, Object>> impacts, String fallback) {
        if (impacts == null || impacts.isEmpty()) {
            return fallback == null ? "PENDING" : fallback;
        }
        boolean anyApproved = false;
        boolean anyRejected = false;
        boolean anyPending = false;
        for (Map<String, Object> im : impacts) {
            String s = (im == null) ? null : (String) im.get(DETAIL_STATUS_KEY);
            if (s == null || s.isEmpty() || "PENDING".equals(s) || "NOTIFIED".equals(s)) {
                anyPending = true;
            } else if ("APPROVED".equals(s)) {
                anyApproved = true;
            } else if ("REJECTED".equals(s)) {
                anyRejected = true;
            } else {
                anyPending = true;
            }
        }
        if (anyPending) return "PENDING";
        if (anyApproved && !anyRejected) return "APPROVED";
        if (anyRejected && !anyApproved) return "REJECTED";
        if (anyApproved && anyRejected) return "CANCELLED";
        return "PENDING";
    }

    /**
     * 【架构优化】分页查询影响预测列表。
     * 由 ColumnLineageController→ChangeImpactPredictionDao 直调迁移至 Service 层。
     *
     * 契约对齐（2026-08-24）：
     * 表 CHANGE_IMPACT_PREDICTION 采用聚合模型（TARGET=源字段，受影响明细存 IMPACT_DETAIL JSON），
     * 而前端"预测审批记录"表为明细模型（每行 = 源字段→单个受影响字段）。
     * 此处将聚合记录按 IMPACT_DETAIL 展开为明细行返回，补齐前端 bound 的
     * sourceTable / sourceColumn / impactTable / impactColumn 四列。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @param status   状态筛选（PENDING/NOTIFIED/APPROVED/REJECTED），null 表示全部
     * @return 包含 list 和 total 的 Map（list 为明细行）
     */
    public Map<String, Object> getPredictImpactPage(int pageNum, int pageSize, String status) {
        int effectivePage = Math.max(pageNum, 1);
        int effectiveSize = Math.max(pageSize, 1);
        // 空字符串视为 null，避免 DAO 层 SQL 匹配空串
        String effectiveStatus = (status == null || status.trim().isEmpty()) ? null : status.trim();

        List<ChangeImpactPrediction> predictions = changeImpactPredictionDao.findAll(effectiveStatus);
        List<Map<String, Object>> detailRows = new ArrayList<>();
        for (ChangeImpactPrediction p : predictions) {
            detailRows.addAll(flatToDetailRows(p));
        }

        // 在明细行粒度上做内存分页
        int total = detailRows.size();
        int from = (effectivePage - 1) * effectiveSize;
        int to = Math.min(from + effectiveSize, total);
        List<Map<String, Object>> pageRows = from < total ? detailRows.subList(from, to) : new ArrayList<>();

        // source 取自目标（源被变更字段），impact 取自受影响明细
        Map<String, Object> result = new HashMap<>();
        result.put("list", pageRows);
        result.put("total", total);
        return result;
    }

    /**
     * 将一条聚合预测记录展开为"源字段→单个受影响字段"的明细行列表。
     * 返回行包含前端绑定的 sourceTable/sourceColumn/impactTable/impactColumn，
     * 并透传 变更类型/风险/状态/预测时间 等公共字段。
     */
    private List<Map<String, Object>> flatToDetailRows(ChangeImpactPrediction p) {
        List<Map<String, Object>> rows = new ArrayList<>();
        List<Map<String, Object>> impacts = parseImpactDetailList(p.getImpactDetail());

        // 无明细时：至少返回一条仅含源信息、影响字段为空的点位，保证列表仍有记录
        if (impacts.isEmpty()) {
            rows.add(buildDetailRow(p, null, 0));
            return rows;
        }
        for (int i = 0; i < impacts.size(); i++) {
            rows.add(buildDetailRow(p, impacts.get(i), i));
        }
        return rows;
    }

    /**
     * 将 IMPACT_DETAIL JSON 安全解析为 List<Map>；任何异常都返回空列表。
     */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> parseImpactDetailList(String detailJson) {
        List<Map<String, Object>> impacts = new ArrayList<>();
        if (detailJson == null || detailJson.trim().isEmpty()) {
            return impacts;
        }
        try {
            Object parsed = OBJECT_MAPPER.readValue(detailJson, List.class);
            if (parsed instanceof List) {
                for (Object o : (List<?>) parsed) {
                    if (o instanceof Map) {
                        impacts.add((Map<String, Object>) o);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("解析 IMPACT_DETAIL 失败, detail={}", detailJson, e);
        }
        return impacts;
    }

    private Map<String, Object> buildDetailRow(ChangeImpactPrediction p, Map<String, Object> impact, int detailIndex) {
        Map<String, Object> row = new HashMap<>();
        // 明细粒度唯一 ID："{聚合ID}_idx{明细idx}"
        // 前端直接把它当 row.id 传给 reviewPrediction；这样每行"批准/拒绝"只作用于自己
        // 注意分隔符不能用 # 等 URL 特殊字符（浏览器会截断 fragment）
        row.put("id", p.getId() + DETAIL_ID_SEP + detailIndex);
        row.put("predictionId", p.getId());
        row.put("sourceTable", p.getTargetTable());
        row.put("sourceColumn", p.getTargetColumn());
        if (impact != null) {
            row.put("impactTable", impact.get("table"));
            row.put("impactColumn", impact.get("column"));
            // 明细子状态：若该条已被审核过则携带，前端得以单条展示"已批准/已拒绝"
            Object ds = impact.get(DETAIL_STATUS_KEY);
            if (ds instanceof String && !((String) ds).isEmpty()) {
                row.put("status", ds);
            } else {
                // 未审核明细：回退到聚合记录的总体状态（保证首屏展示语义合理）
                row.put("status", p.getStatus());
            }
        } else {
            row.put("status", p.getStatus());
        }
        row.put("impactLevel", p.getImpactLevel());
        row.put("predictTime", p.getPredictTime());
        row.put("changeType", p.getChangeType());
        row.put("affectedTables", p.getAffectedTables());
        row.put("affectedFields", p.getAffectedFields());
        return row;
    }
}
