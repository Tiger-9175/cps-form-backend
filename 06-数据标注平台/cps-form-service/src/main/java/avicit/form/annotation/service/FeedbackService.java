package avicit.form.annotation.service;

import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.PageParam;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.FeedbackDao;
import avicit.form.annotation.dao.EvalDao;
import avicit.form.annotation.dao.ReleaseDao;
import avicit.form.annotation.dao.TaskDao;
import avicit.form.annotation.dto.FeedbackRequest;
import avicit.form.annotation.dto.FeedbackToTaskRequest;
import avicit.form.annotation.dto.TaskRequest;
import avicit.form.annotation.entity.AnDatasetRelease;
import avicit.form.annotation.entity.AnEvalCase;
import avicit.form.annotation.entity.AnFeedback;
import avicit.form.annotation.entity.AnTask;
import avicit.form.annotation.entity.AnTaskItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 反馈闭环：提交、分诊、修复、关闭。 */
@DS("lcqd")
@Service("anfeedbackService")
public class FeedbackService {

    @Autowired
    private FeedbackDao feedbackDao;

    @Autowired
    private ReleaseDao releaseDao;

    @Autowired
    private TaskDao taskDao;

    @Autowired
    private EvalDao evalDao;

    @Autowired
    private TaskService taskService;

    @Autowired
    private LogService logService;

    public PageResult<AnFeedback> page(String status, Long releaseId, String keyword,
                                       Integer pageNum, Integer pageSize) {
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnFeedback> rows = feedbackDao.selectPage(status, releaseId, keyword,
                PageParam.offset(num, size), size);
        return new PageResult<AnFeedback>(rows,
                feedbackDao.countPage(status, releaseId, keyword), num, size);
    }

    public AnFeedback detail(Long id) {
        AnFeedback feedback = feedbackDao.selectById(id);
        if (feedback == null) {
            throw new BizException("反馈不存在");
        }
        return feedback;
    }

    @Transactional(rollbackFor = Exception.class)
    public AnFeedback create(FeedbackRequest request) {
        if (request == null || isBlank(request.getTitle())) {
            throw new BizException("反馈标题不能为空");
        }
        String source = request.getSource() == null ? "USER" : request.getSource().trim().toUpperCase();
        if (!"MODEL".equals(source) && !"RAG".equals(source) && !"USER".equals(source)) {
            throw new BizException("反馈来源仅支持 MODEL / RAG / USER");
        }
        String severity = request.getSeverity() == null ? "NORMAL" : request.getSeverity().trim().toUpperCase();
        if (!"LOW".equals(severity) && !"NORMAL".equals(severity) && !"HIGH".equals(severity)) {
            throw new BizException("严重程度仅支持 LOW / NORMAL / HIGH");
        }
        AnFeedback feedback = new AnFeedback();
        feedback.setReleaseId(request.getReleaseId());
        feedback.setDatasetId(request.getDatasetId());
        feedback.setTaskItemId(request.getTaskItemId());
        feedback.setCaseId(request.getCaseId());
        feedback.setSource(source);
        feedback.setTitle(request.getTitle().trim());
        feedback.setContent(request.getContent());
        feedback.setSeverity(severity);
        feedback.setStatus("OPEN");
        feedback.setCreateBy(RequestContext.currentOperator());
        feedbackDao.insert(feedback);

        logService.record("FEEDBACK", "CREATE", "FEEDBACK", feedback.getId(),
                source + " / " + severity + " / " + feedback.getTitle());
        return feedbackDao.selectById(feedback.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public AnFeedback triage(Long id, String status) {
        AnFeedback feedback = detail(id);
        String target = status == null ? "" : status.trim().toUpperCase();
        if (!FeedbackStateMachine.canTransition(feedback.getStatus(), target)) {
            throw new BizException("不允许从 " + feedback.getStatus() + " 流转到 " + target);
        }
        feedbackDao.updateStatus(id, target, RequestContext.currentOperator());
        logService.record("FEEDBACK", target, "FEEDBACK", id, feedback.getTitle());
        return feedbackDao.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> toTask(Long id, FeedbackToTaskRequest request) {
        AnFeedback feedback = detail(id);
        if (feedback.getLinkedTaskId() != null) {
            throw new BizException("该反馈已关联任务：" + feedback.getLinkedTaskId());
        }
        AnDatasetRelease release = feedback.getReleaseId() == null
                ? null : releaseDao.selectById(feedback.getReleaseId());
        Long templateId = request == null ? null : request.getTemplateId();
        if (templateId == null && release != null) {
            templateId = release.getTemplateId();
        }
        Long datasetId = feedback.getDatasetId() != null
                ? feedback.getDatasetId() : (release == null ? null : release.getDatasetId());
        if (templateId == null || datasetId == null) {
            throw new BizException("无法确定模板或数据集，请手动指定模板");
        }

        List<Long> itemIds = request == null ? null : request.getItemIds();
        if (itemIds == null || itemIds.isEmpty()) {
            itemIds = new ArrayList<Long>();
            if (feedback.getTaskItemId() != null) {
                AnTaskItem item = taskDao.selectItemById(feedback.getTaskItemId());
                if (item != null && item.getDatasetItemId() != null) {
                    itemIds.add(item.getDatasetItemId());
                }
            } else if (feedback.getCaseId() != null) {
                AnEvalCase evalCase = evalDao.selectCaseById(feedback.getCaseId());
                if (evalCase != null && evalCase.getDatasetItemId() != null) {
                    itemIds.add(evalCase.getDatasetItemId());
                }
            }
        }
        if (itemIds.isEmpty()) {
            throw new BizException("反馈未关联具体样本，请指定 itemIds 后再转任务");
        }

        TaskRequest taskRequest = new TaskRequest();
        taskRequest.setTaskName("补标-" + feedback.getTitle());
        taskRequest.setTemplateId(templateId);
        taskRequest.setDatasetId(datasetId);
        taskRequest.setItemIds(itemIds);
        taskRequest.setDifficulty("NORMAL");
        taskRequest.setPointPerItem(java.math.BigDecimal.ONE);
        taskRequest.setRemark("由反馈 #" + id + " 转入");
        AnTask task = taskService.create(taskRequest);
        if (request != null && (Boolean.TRUE.equals(request.getAutoPublish())
                || !isBlank(request.getAssigneeId()))) {
            taskService.publish(task.getId());
        }
        if (request != null && !isBlank(request.getAssigneeId())) {
            taskService.assign(task.getId(), request.getAssigneeId(),
                    isBlank(request.getAssigneeName()) ? request.getAssigneeId() : request.getAssigneeName(), 1);
        }
        task = taskService.detail(task.getId());

        feedbackDao.updateTaskLink(id, task.getId(), "TRIAGED", RequestContext.currentOperator());
        logService.record("FEEDBACK", "TO_TASK", "FEEDBACK", id,
                "创建补标任务 " + task.getTaskCode());

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("feedback", feedbackDao.selectById(id));
        result.put("task", task);
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        AnFeedback feedback = detail(id);
        if (feedback.getLinkedTaskId() != null) {
            throw new BizException("该反馈已关联补标任务，不能删除");
        }
        if (!"CLOSED".equals(feedback.getStatus())) {
            throw new BizException("仅已关闭的反馈可以删除");
        }
        int affected = feedbackDao.deleteById(id);
        if (affected == 0) {
            throw new BizException("删除失败，反馈状态已变化");
        }
        logService.record("FEEDBACK", "DELETE", "FEEDBACK", id, feedback.getTitle());
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
