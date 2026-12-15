package avicit.form.dataproduct.work.application;

import avicit.form.dataproduct.common.api.DpPageParam;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.common.exception.DpBizException;
import avicit.form.dataproduct.common.util.DpHashUtil;
import avicit.form.dataproduct.settlement.application.DpSettlementService;
import avicit.form.dataproduct.spec.dao.DpSpecDao;
import avicit.form.dataproduct.spec.domain.DpGuideline;
import avicit.form.dataproduct.spec.domain.DpTemplate;
import avicit.form.dataproduct.work.dao.DpWorkDao;
import avicit.form.dataproduct.work.domain.DpQcReview;
import avicit.form.dataproduct.work.domain.DpSubmission;
import avicit.form.dataproduct.work.domain.DpTask;
import avicit.form.dataproduct.work.domain.DpWorkItem;
import avicit.form.dataproduct.work.dto.DpQcRequest;
import avicit.form.dataproduct.work.dto.DpWorkItemView;
import avicit.form.dataproduct.work.dto.DpWorkbenchSchema;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 工作项 / 提交 / 质检应用服务。
 *
 * <p>工作项状态机：PENDING → CLAIMED → IN_PROGRESS → SUBMITTED → QC_PASSED / QC_REJECTED → ACCEPTED。</p>
 */
@DS("lcqd")
@Service("dpWorkService")
public class DpWorkService {

    private static final Set<String> EDITABLE_STATUS = new HashSet<String>(
            Arrays.asList("CLAIMED", "IN_PROGRESS", "QC_REJECTED"));

    @Autowired
    private DpWorkDao workDao;

    @Autowired
    private DpSpecDao specDao;

    @Autowired
    private DpSettlementService settlementService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ---------------------------------------------------------------
    // 工作项
    // ---------------------------------------------------------------

    public DpPageResult<DpWorkItemView> pool(Long taskId, String taskType, String keyword,
                                             Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpWorkItemView> items = workDao.selectPoolPage(taskId, keyword, taskType,
                DpPageParam.offset(num, size), size);
        long total = workDao.countPool(taskId, keyword, taskType);
        return DpPageResult.of(items, total, num, size);
    }

    public List<Map<String, Object>> poolSummary(Long taskId, String keyword) {
        return workDao.selectPoolSummary(taskId, keyword);
    }

    public DpPageResult<DpWorkItemView> mine(String status, String taskType,
                                             Integer pageNum, Integer pageSize) {
        String userId = DpRequestContext.currentUserId();
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpWorkItemView> items = workDao.selectMinePage(userId, status, taskType,
                DpPageParam.offset(num, size), size);
        long total = workDao.countMine(userId, status, taskType);
        return DpPageResult.of(items, total, num, size);
    }

    public List<Map<String, Object>> mineSummary(String status) {
        return workDao.selectMineSummary(DpRequestContext.currentUserId(), status);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpWorkItemView claim(Long id) {
        DpWorkItemView view = requireWorkItem(id);
        DpTask task = requireTask(view.getTaskId());
        if (!"PUBLISHED".equals(task.getStatus()) && !"IN_PROGRESS".equals(task.getStatus())) {
            throw new DpBizException("DP-409-060", "任务不在可领取状态");
        }
        String userId = DpRequestContext.currentUserId();
        if (task.getQuotaPerUser() != null && task.getQuotaPerUser() > 0
                && workDao.countUserClaimed(task.getId(), userId) >= task.getQuotaPerUser()) {
            throw new DpBizException("DP-409-061", "已达到该任务的领取上限");
        }
        int affected = workDao.claimWorkItem(id, userId, DpRequestContext.currentUserName());
        if (affected == 0) {
            throw new DpBizException("DP-409-062", "工作项已被领取，请刷新后重试");
        }
        if ("PUBLISHED".equals(task.getStatus())) {
            workDao.updateTaskStatus(task.getId(), "IN_PROGRESS", userId);
        }
        workDao.insertEvent(id, "PENDING", "CLAIMED", "CLAIM", userId,
                DpRequestContext.currentUserName(), null);
        workDao.refreshTaskCounters(task.getId());
        return workDao.selectWorkItemView(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpWorkItemView saveDraft(Long id, String draftJson) {
        DpWorkItemView view = requireOwnWorkItem(id);
        if (!EDITABLE_STATUS.contains(view.getStatus())) {
            throw new DpBizException("DP-409-063", "当前状态不能保存草稿：" + view.getStatus());
        }
        workDao.saveDraft(id, draftJson);
        return workDao.selectWorkItemView(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpSubmission submit(Long id, String resultJson) {
        DpWorkItemView view = requireOwnWorkItem(id);
        if (!EDITABLE_STATUS.contains(view.getStatus())) {
            throw new DpBizException("DP-409-064", "当前状态不能提交：" + view.getStatus());
        }
        if (isBlank(resultJson)) {
            throw new DpBizException("DP-400-070", "标注结果不能为空");
        }
        int versionNo = workDao.selectMaxSubmissionVersion(id) + 1;
        DpSubmission submission = new DpSubmission();
        submission.setWorkItemId(id);
        submission.setVersionNo(versionNo);
        submission.setResultJson(resultJson);
        submission.setResultHash(DpHashUtil.sha256(resultJson));
        submission.setSubmitBy(DpRequestContext.currentUserId());
        workDao.insertSubmission(submission);
        workDao.markSubmitted(id, submission.getId());
        workDao.insertEvent(id, view.getStatus(), "SUBMITTED", "SUBMIT",
                DpRequestContext.currentUserId(), DpRequestContext.currentUserName(), null);
        workDao.refreshTaskCounters(view.getTaskId());
        return workDao.selectSubmissionById(submission.getId());
    }

    public List<DpSubmission> submissions(Long workItemId) {
        requireWorkItem(workItemId);
        return workDao.selectSubmissions(workItemId);
    }

    public List<Map<String, Object>> events(Long workItemId) {
        requireWorkItem(workItemId);
        return workDao.selectEvents(workItemId);
    }

    /**
     * 标注工作台上下文：按模板加载 schema、标签集与规范。
     */
    public DpWorkbenchSchema schema(Long workItemId) {
        DpWorkItemView view = requireWorkItem(workItemId);
        DpTask task = requireTask(view.getTaskId());
        DpWorkbenchSchema schema = new DpWorkbenchSchema();
        schema.setWorkItemId(workItemId);
        schema.setAnnotatorSlot(view.getAnnotatorSlot());
        schema.setStatus(view.getStatus());
        schema.setDraftJson(view.getDraftJson());
        schema.setTaskId(task.getId());
        schema.setTaskName(task.getTaskName());
        schema.setDataType(task.getDataType());
        schema.setTaskType(task.getTaskType());
        schema.setTemplateId(task.getTemplateId());
        if (task.getTemplateId() != null) {
            DpTemplate template = specDao.selectTemplateById(task.getTemplateId());
            if (template != null) {
                schema.setSchemaJson(template.getSchemaJson());
                if (template.getLabelSetId() != null) {
                    schema.setLabels(specDao.selectLabels(template.getLabelSetId()));
                }
            }
        }
        if (task.getGuidelineId() != null) {
            DpGuideline guideline = specDao.selectGuidelineById(task.getGuidelineId());
            if (guideline != null) {
                schema.setGuidelineTitle(guideline.getTitle());
                schema.setGuidelineContent(guideline.getContent());
            }
        }
        return schema;
    }

    /** 同一任务同一样本的所有标注槽提交（用于双检对照/仲裁）。 */
    public List<Map<String, Object>> peers(Long workItemId) {
        DpWorkItemView view = requireWorkItem(workItemId);
        return workDao.selectItemSubmissions(view.getTaskId(), view.getItemId());
    }

    // ---------------------------------------------------------------
    // 质检
    // ---------------------------------------------------------------

    public DpPageResult<DpWorkItemView> qcPending(Long taskId, String taskType,
                                                  Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpWorkItemView> items = workDao.selectQcPendingPage(taskId, taskType,
                DpPageParam.offset(num, size), size);
        long total = workDao.countQcPending(taskId, taskType);
        return DpPageResult.of(items, total, num, size);
    }

    public List<Map<String, Object>> qcPendingSummary(Long taskId) {
        return workDao.selectQcPendingSummary(taskId);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpWorkItemView review(Long id, DpQcRequest request) {
        DpRequestContext.requireAdmin();
        if (request == null || isBlank(request.getResult())) {
            throw new DpBizException("DP-400-071", "请指定质检结果 PASS/REJECT");
        }
        String result = request.getResult().trim().toUpperCase();
        if (!"PASS".equals(result) && !"REJECT".equals(result)) {
            throw new DpBizException("DP-400-072", "质检结果仅支持 PASS/REJECT");
        }
        DpWorkItemView view = requireWorkItem(id);
        if (!"SUBMITTED".equals(view.getStatus())) {
            throw new DpBizException("DP-409-065", "只有已提交的工作项可以质检");
        }
        if (view.getCurrentSubmissionId() == null) {
            throw new DpBizException("DP-409-066", "工作项缺少提交记录");
        }
        DpTask task = requireTask(view.getTaskId());

        DpQcReview review = new DpQcReview();
        review.setTaskId(task.getId());
        review.setWorkItemId(id);
        review.setSubmissionId(view.getCurrentSubmissionId());
        review.setReviewType(mapReviewType(task.getReviewMode()));
        review.setQcUserId(DpRequestContext.currentUserId());
        review.setQcUserName(DpRequestContext.currentUserName());
        review.setQcResult(result);
        review.setScore(request.getScore());
        review.setIssueType(request.getIssueType());
        review.setRemark(request.getRemark());
        workDao.insertQcReview(review);

        if ("PASS".equals(result)) {
            workDao.updateSubmissionStatus(view.getCurrentSubmissionId(), "APPROVED", request.getRemark());
            workDao.markQcPassed(id);
            workDao.insertEvent(id, "SUBMITTED", "QC_PASSED", "QC_PASS",
                    DpRequestContext.currentUserId(), DpRequestContext.currentUserName(), request.getRemark());
        } else {
            if (isBlank(request.getRemark())) {
                throw new DpBizException("DP-400-073", "驳回时必须填写原因");
            }
            workDao.updateSubmissionStatus(view.getCurrentSubmissionId(), "REJECTED", request.getRemark());
            workDao.markQcRejected(id);
            workDao.insertEvent(id, "SUBMITTED", "QC_REJECTED", "QC_REJECT",
                    DpRequestContext.currentUserId(), DpRequestContext.currentUserName(), request.getRemark());
        }
        workDao.refreshTaskCounters(task.getId());
        refreshConsensus(task.getId(), view.getItemId());
        return workDao.selectWorkItemView(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpWorkItemView accept(Long id) {
        DpRequestContext.requireAdmin();
        DpWorkItemView view = requireWorkItem(id);
        if (!"QC_PASSED".equals(view.getStatus())) {
            throw new DpBizException("DP-409-067", "只有质检通过的工作项可以验收");
        }
        workDao.markAccepted(id);
        workDao.insertEvent(id, "QC_PASSED", "ACCEPTED", "ACCEPT",
                DpRequestContext.currentUserId(), DpRequestContext.currentUserName(), null);
        workDao.refreshTaskCounters(view.getTaskId());
        DpTask task = requireTask(view.getTaskId());
        BigDecimal price = task.getPricePerItem() == null ? BigDecimal.ZERO : task.getPricePerItem();
        BigDecimal point = task.getPointPerItem() == null ? BigDecimal.ZERO : task.getPointPerItem();
        workDao.setWorkItemAmounts(id, price, point);
        if (view.getAssigneeId() != null && point.compareTo(BigDecimal.ZERO) > 0) {
            settlementService.creditPoints(view.getAssigneeId(), point, "WORK_ITEM",
                    String.valueOf(id), "标注验收通过：" + view.getTaskName());
        }
        return workDao.selectWorkItemView(id);
    }

    /**
     * 双检仲裁：在同一样本的多槽提交中指定采纳的提交，其余槽驳回。
     */
    @Transactional(rollbackFor = Exception.class)
    public DpWorkItemView arbitrate(Long id, Long submissionId, String remark) {
        DpRequestContext.requireAdmin();
        DpWorkItemView target = requireWorkItem(id);
        if (submissionId == null) {
            throw new DpBizException("DP-400-074", "请指定采纳的提交");
        }
        List<DpWorkItem> slots = workDao.selectItemWorkItems(target.getTaskId(), target.getItemId());
        Long adoptedWorkItemId = null;
        for (DpWorkItem slot : slots) {
            boolean adopted = submissionId.equals(slot.getCurrentSubmissionId());
            if (adopted) {
                adoptedWorkItemId = slot.getId();
                DpTask task = requireTask(target.getTaskId());
                BigDecimal price = task.getPricePerItem() == null ? BigDecimal.ZERO : task.getPricePerItem();
                BigDecimal point = task.getPointPerItem() == null ? BigDecimal.ZERO : task.getPointPerItem();
                workDao.setWorkItemAmounts(slot.getId(), price, point);
                workDao.markAccepted(slot.getId());
                workDao.updateSubmissionStatus(submissionId, "APPROVED", remark);
                workDao.insertEvent(slot.getId(), slot.getStatus(), "ACCEPTED", "ARBITRATE",
                        DpRequestContext.currentUserId(), DpRequestContext.currentUserName(), remark);
            } else if (slot.getCurrentSubmissionId() != null
                    && !"ACCEPTED".equals(slot.getStatus())) {
                workDao.markQcRejected(slot.getId());
                workDao.updateSubmissionStatus(slot.getCurrentSubmissionId(), "REJECTED", "仲裁落选");
                workDao.insertEvent(slot.getId(), slot.getStatus(), "QC_REJECTED", "ARBITRATE_LOSE",
                        DpRequestContext.currentUserId(), DpRequestContext.currentUserName(), remark);
            }
        }
        if (adoptedWorkItemId == null) {
            throw new DpBizException("DP-400-075", "指定的提交不属于该样本");
        }
        workDao.refreshTaskCounters(target.getTaskId());
        return workDao.selectWorkItemView(adoptedWorkItemId);
    }

    // ---------------------------------------------------------------

    /**
     * 双检一致性：BOX 结果算平均 IoU，其余算标签 Jaccard（记为 KAPPA 近似）。
     */
    private void refreshConsensus(Long taskId, Long itemId) {
        List<Map<String, Object>> slots = workDao.selectItemSubmissions(taskId, itemId);
        List<String> results = new ArrayList<String>();
        for (Map<String, Object> slot : slots) {
            Object value = slot.get("resultJson");
            if (value != null && !String.valueOf(value).trim().isEmpty()) {
                results.add(String.valueOf(value));
            }
        }
        if (results.size() < 2) {
            return;
        }
        try {
            JsonNode first = objectMapper.readTree(results.get(0));
            JsonNode second = objectMapper.readTree(results.get(1));
            String metric;
            double score;
            if (first.has("boxes") && second.has("boxes")) {
                metric = "IOU";
                score = avgIou(first.get("boxes"), second.get("boxes"));
            } else {
                metric = "KAPPA";
                score = jaccard(labelSet(first), labelSet(second));
            }
            Map<String, Object> detail = new LinkedHashMap<String, Object>();
            detail.put("metric", metric);
            detail.put("score", score);
            detail.put("slotCount", results.size());
            String detailJson = objectMapper.writeValueAsString(detail);
            BigDecimal value = BigDecimal.valueOf(score).setScale(4, BigDecimal.ROUND_HALF_UP);
            if (workDao.countConsensus(taskId, itemId, metric) > 0) {
                workDao.updateConsensus(taskId, itemId, metric, value, detailJson);
            } else {
                workDao.insertConsensus(taskId, itemId, metric, value, detailJson);
            }
        } catch (Exception ignored) {
            // 结果不是合法 JSON 时跳过一致性计算
        }
    }

    private Set<String> labelSet(JsonNode root) {
        Set<String> labels = new HashSet<String>();
        JsonNode node = root.get("labels");
        if (node != null && node.isArray()) {
            for (JsonNode item : node) {
                if (item.isTextual()) {
                    labels.add(item.asText());
                } else if (item.has("key")) {
                    labels.add(item.get("key").asText());
                } else if (item.has("label")) {
                    labels.add(item.get("label").asText());
                }
            }
        }
        return labels;
    }

    private double jaccard(Set<String> first, Set<String> second) {
        if (first.isEmpty() && second.isEmpty()) {
            return 1.0;
        }
        Set<String> intersection = new HashSet<String>(first);
        intersection.retainAll(second);
        Set<String> union = new HashSet<String>(first);
        union.addAll(second);
        return union.isEmpty() ? 1.0 : (double) intersection.size() / union.size();
    }

    private double avgIou(JsonNode boxesA, JsonNode boxesB) {
        if (boxesA == null || boxesB == null || boxesA.size() == 0 || boxesB.size() == 0) {
            return 0.0;
        }
        double total = 0;
        int count = Math.min(boxesA.size(), boxesB.size());
        for (int i = 0; i < count; i++) {
            total += iou(boxesA.get(i), boxesB.get(i));
        }
        return total / count;
    }

    private double iou(JsonNode a, JsonNode b) {
        double ax = number(a, "x");
        double ay = number(a, "y");
        double aw = number(a, "w");
        double ah = number(a, "h");
        double bx = number(b, "x");
        double by = number(b, "y");
        double bw = number(b, "w");
        double bh = number(b, "h");
        double left = Math.max(ax, bx);
        double top = Math.max(ay, by);
        double right = Math.min(ax + aw, bx + bw);
        double bottom = Math.min(ay + ah, by + bh);
        double inter = Math.max(0, right - left) * Math.max(0, bottom - top);
        double union = aw * ah + bw * bh - inter;
        return union <= 0 ? 0.0 : inter / union;
    }

    private double number(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null ? 0.0 : value.asDouble(0.0);
    }

    private DpWorkItemView requireWorkItem(Long id) {
        DpWorkItemView view = workDao.selectWorkItemView(id);
        if (view == null) {
            throw new DpBizException("DP-404-040", "工作项不存在");
        }
        return view;
    }

    private DpWorkItemView requireOwnWorkItem(Long id) {
        DpWorkItemView view = requireWorkItem(id);
        String userId = DpRequestContext.currentUserId();
        if (view.getAssigneeId() == null || !view.getAssigneeId().equals(userId)) {
            throw new DpBizException("DP-403-010", "只能操作自己领取的工作项");
        }
        return view;
    }

    private DpTask requireTask(Long id) {
        DpTask task = workDao.selectTaskById(id);
        if (task == null) {
            throw new DpBizException("DP-404-034", "任务不存在");
        }
        return task;
    }

    private String mapReviewType(String reviewMode) {
        if ("DOUBLE".equals(reviewMode) || "GOLD".equals(reviewMode)) {
            return reviewMode;
        }
        return "SINGLE";
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
