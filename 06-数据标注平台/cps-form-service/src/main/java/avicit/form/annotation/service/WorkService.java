package avicit.form.annotation.service;

import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.PageParam;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.TaskDao;
import avicit.form.annotation.entity.AnAnnotation;
import avicit.form.annotation.entity.AnTaskItem;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 标注作业服务：工作台取题、草稿、提交、我的任务列表。
 */
@DS("lcqd")
@Service("anworkService")
public class WorkService {

    @Autowired
    private TaskDao taskDao;

    @Autowired
    private LogService logService;

    /** 工作台取题（联查任务/模板/样本），仅本人或管理端可看。 */
    public AnTaskItem detail(Long itemId) {
        AnTaskItem item = taskDao.selectWorkItem(itemId);
        if (item == null) {
            throw new BizException("任务包不存在或已删除");
        }
        String current = RequestContext.currentOperator();
        if (!RequestContext.isAdmin() && !current.equals(item.getAssigneeId())) {
            throw new BizException("该任务包不属于你，无法查看");
        }
        return item;
    }

    /** 继续标注：返回最近一个待处理任务包。 */
    public AnTaskItem next() {
        AnTaskItem next = taskDao.selectNextWorkItem(RequestContext.currentOperator());
        if (next == null) {
            return null;
        }
        return detail(next.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveDraft(Long itemId, String draftJson) {
        AnTaskItem item = requireOwn(itemId);
        if (draftJson != null && !draftJson.trim().isEmpty()) {
            parse(draftJson);
        }
        int affected = taskDao.saveDraft(itemId, draftJson, item.getAssigneeId());
        if (affected == 0) {
            throw new BizException("当前状态不允许保存草稿");
        }
    }

    /**
     * 提交标注：生成新版本 → 更新任务包 → 重算任务计数。
     */
    @Transactional(rollbackFor = Exception.class)
    public AnTaskItem submit(Long itemId, String resultJson) {
        AnTaskItem item = requireOwn(itemId);
        if (!"CLAIMED".equals(item.getStatus()) && !"ANNOTATING".equals(item.getStatus())
                && !"QC_REJECTED".equals(item.getStatus())) {
            throw new BizException("当前状态不允许提交（" + item.getStatus() + "）");
        }
        JSONObject result = parse(resultJson);
        validateResult(item.getTaskType(), result);

        int version = (item.getVersionNo() == null ? 0 : item.getVersionNo()) + 1;

        AnAnnotation annotation = new AnAnnotation();
        annotation.setTaskItemId(itemId);
        annotation.setVersionNo(version);
        annotation.setResultJson(resultJson);
        annotation.setSubmitBy(RequestContext.currentOperator());
        annotation.setStatus("SUBMITTED");
        taskDao.insertAnnotation(annotation);

        int affected = taskDao.submitItem(itemId, resultJson, version);
        if (affected == 0) {
            throw new BizException("提交失败：任务包状态已变化，请刷新后重试");
        }
        taskDao.refreshCounters(item.getTaskId());

        logService.record("WORK", "SUBMIT", "TASK_ITEM", itemId,
                "第 " + version + " 次提交");
        return taskDao.selectWorkItem(itemId);
    }

    /**
     * 预填：把模型/规则结果写入草稿，标注员只做复核。
     * 管理端调用，不校验领取人；状态仍限 CLAIMED/ANNOTATING/QC_REJECTED。
     */
    @Transactional(rollbackFor = Exception.class)
    public void prefill(Long itemId, String draftJson) {
        AnTaskItem item = taskDao.selectItemById(itemId);
        if (item == null) {
            throw new BizException("任务包不存在或已删除");
        }
        if ("SUBMITTED".equals(item.getStatus()) || "QC_PASSED".equals(item.getStatus())
                || "ACCEPTED".equals(item.getStatus())) {
            throw new BizException("当前状态不允许预填（" + item.getStatus() + "）");
        }
        if (draftJson == null || draftJson.trim().isEmpty()) {
            throw new BizException("预填内容不能为空");
        }
        parse(draftJson);
        int affected = taskDao.prefillDraft(itemId, draftJson);
        if (affected == 0) {
            throw new BizException("预填失败：任务包状态已变化，请刷新后重试");
        }
        logService.record("WORK", "PREFILL", "TASK_ITEM", itemId, "预填草稿 " + draftJson.length() + " 字符");
    }

    public PageResult<AnTaskItem> myItems(String status, String statusGroup,
                                          Integer pageNum, Integer pageSize) {
        String userId = RequestContext.currentOperator();
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnTaskItem> rows = taskDao.selectMyItems(userId, status, statusGroup,
                PageParam.offset(num, size), size);
        return new PageResult<AnTaskItem>(rows, taskDao.countMyItems(userId, status, statusGroup), num, size);
    }

    // ---------------------------------------------------------------

    private AnTaskItem requireOwn(Long itemId) {
        AnTaskItem item = taskDao.selectItemById(itemId);
        if (item == null) {
            throw new BizException("任务包不存在或已删除");
        }
        String current = RequestContext.currentOperator();
        if (!current.equals(item.getAssigneeId())) {
            throw new BizException("该任务包不属于你");
        }
        return item;
    }

    private JSONObject parse(String json) {
        if (json == null || json.trim().isEmpty()) {
            throw new BizException("标注结果不能为空");
        }
        try {
            return JSON.parseObject(json);
        } catch (Exception e) {
            throw new BizException("标注结果不是合法 JSON：" + e.getMessage());
        }
    }

    /** 按题型做最小结构校验，避免空提交。 */
    private void validateResult(String taskType, JSONObject result) {
        if (result == null || result.isEmpty()) {
            throw new BizException("标注结果不能为空");
        }
        if ("BBOX".equals(taskType)) {
            JSONArray boxes = result.getJSONArray("boxes");
            if (boxes == null || boxes.isEmpty()) {
                throw new BizException("请至少框选一个目标");
            }
        } else if ("SEG".equals(taskType)) {
            JSONArray shapes = result.getJSONArray("shapes");
            if (shapes == null || shapes.isEmpty()) {
                throw new BizException("请至少绘制一个多边形");
            }
        } else if ("CLS".equals(taskType)) {
            JSONArray labels = result.getJSONArray("labels");
            if (labels == null || labels.isEmpty()) {
                throw new BizException("请选择至少一个标签");
            }
        } else if ("NER".equals(taskType)) {
            JSONArray entities = result.getJSONArray("entities");
            if (entities == null || entities.isEmpty()) {
                throw new BizException("请至少标注一个实体");
            }
        } else if ("TRANSCRIPT".equals(taskType)) {
            String transcript = result.getString("transcript");
            JSONArray segments = result.getJSONArray("segments");
            if ((transcript == null || transcript.trim().isEmpty()) && (segments == null || segments.isEmpty())) {
                throw new BizException("请填写转写文本或切分区间");
            }
        } else if ("FRAME_TAG".equals(taskType)) {
            JSONArray tags = result.getJSONArray("tags");
            if (tags == null || tags.isEmpty()) {
                throw new BizException("请至少打一个时间点标签");
            }
        } else if ("FORM".equals(taskType)) {
            JSONObject fields = result.getJSONObject("fields");
            if (fields == null || fields.isEmpty()) {
                throw new BizException("请至少核对一个字段");
            }
        }
    }
}
