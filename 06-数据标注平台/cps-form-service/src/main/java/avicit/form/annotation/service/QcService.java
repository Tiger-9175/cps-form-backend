package avicit.form.annotation.service;

import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.PageParam;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.QcDao;
import avicit.form.annotation.dao.TaskDao;
import avicit.form.annotation.dao.WalletDao;
import avicit.form.annotation.dto.QcReviewRequest;
import avicit.form.annotation.entity.AnQcRecord;
import avicit.form.annotation.entity.AnTaskItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 质检服务：通过 / 驳回（可返修重提），不允许质检本人标注。
 */
@DS("lcqd")
@Service("anqcService")
public class QcService {

    @Autowired
    private QcDao qcDao;

    @Autowired
    private TaskDao taskDao;

    @Autowired
    private WalletDao walletDao;

    @Autowired
    private LogService logService;

    public PageResult<AnTaskItem> pending(Long taskId, String keyword, Integer pageNum, Integer pageSize) {
        RequestContext.requireAdmin();
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnTaskItem> rows = qcDao.selectPendingPage(taskId, keyword, PageParam.offset(num, size), size);
        return new PageResult<AnTaskItem>(rows, qcDao.selectPendingCount(taskId, keyword), num, size);
    }

    public AnTaskItem detail(Long itemId) {
        RequestContext.requireAdmin();
        AnTaskItem item = taskDao.selectWorkItem(itemId);
        if (item == null) {
            throw new BizException("任务包不存在或已删除");
        }
        return item;
    }

    public List<AnQcRecord> records(Long itemId) {
        return qcDao.selectRecords(itemId);
    }

    public Map<String, Object> stats() {
        return qcDao.selectQcStats(RequestContext.currentOperator());
    }

    @Transactional(rollbackFor = Exception.class)
    public AnTaskItem review(Long itemId, QcReviewRequest request) {
        RequestContext.requireAdmin();
        if (request == null || request.getResult() == null) {
            throw new BizException("请选择质检结论");
        }
        String qcUserId = RequestContext.currentOperator();
        String qcUserName = RequestContext.currentOperatorName();
        boolean pass = "PASS".equalsIgnoreCase(request.getResult());
        if (!pass && !"REJECT".equalsIgnoreCase(request.getResult())) {
            throw new BizException("非法的质检结论：" + request.getResult());
        }

        AnTaskItem item = taskDao.selectItemById(itemId);
        if (item == null) {
            throw new BizException("任务包不存在或已删除");
        }
        if (!"SUBMITTED".equals(item.getStatus())) {
            throw new BizException("该任务包不在待质检状态（" + item.getStatus() + "）");
        }
        if (qcUserId.equals(item.getAssigneeId())) {
            throw new BizException("不能质检本人标注的任务包");
        }
        if (!pass && (request.getRemark() == null || request.getRemark().trim().isEmpty())) {
            throw new BizException("驳回必须填写问题说明");
        }

        String status = pass ? "QC_PASSED" : "QC_REJECTED";
        BigDecimal score = request.getScore() == null
                ? (pass ? new BigDecimal("90") : new BigDecimal("60")) : request.getScore();

        int affected = taskDao.reviewItem(itemId, status, qcUserId, qcUserName,
                request.getRemark(), score);
        if (affected == 0) {
            throw new BizException("质检失败：任务包状态已变化，请刷新后重试");
        }

        AnQcRecord record = new AnQcRecord();
        record.setTaskId(item.getTaskId());
        record.setTaskItemId(itemId);
        record.setQcUserId(qcUserId);
        record.setQcUserName(qcUserName);
        record.setQcResult(pass ? "PASS" : "REJECT");
        record.setScore(score);
        record.setIssueType(request.getIssueType() == null ? "NONE" : request.getIssueType());
        record.setRemark(request.getRemark());
        record.setTimeCostMs(request.getTimeCostMs());
        qcDao.insertRecord(record);

        if (item.getVersionNo() != null) {
            taskDao.updateAnnotationStatus(itemId, item.getVersionNo(),
                    pass ? "APPROVED" : "REJECTED", request.getRemark());
        }
        taskDao.refreshCounters(item.getTaskId());
        if (item.getAssigneeId() != null) {
            walletDao.updateMemberStats(item.getAssigneeId());
        }

        logService.record("QC", pass ? "PASS" : "REJECT", "TASK_ITEM", itemId,
                request.getRemark() == null ? "" : request.getRemark());
        return taskDao.selectWorkItem(itemId);
    }
}
