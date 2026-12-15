package avicit.form.dataproduct.work.application;

import avicit.form.dataproduct.common.api.DpPageParam;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.common.exception.DpBizException;
import avicit.form.dataproduct.common.util.DpCodeUtil;
import avicit.form.dataproduct.dataset.dao.DpDatasetDao;
import avicit.form.dataproduct.dataset.domain.DpDataset;
import avicit.form.dataproduct.dataset.domain.DpDatasetVersion;
import avicit.form.dataproduct.dataset.dto.DpVersionItemView;
import avicit.form.dataproduct.spec.dao.DpSpecDao;
import avicit.form.dataproduct.spec.domain.DpGuideline;
import avicit.form.dataproduct.spec.domain.DpTemplate;
import avicit.form.dataproduct.work.dao.DpWorkDao;
import avicit.form.dataproduct.work.domain.DpTask;
import avicit.form.dataproduct.work.domain.DpWorkItem;
import avicit.form.dataproduct.work.dto.DpTaskRequest;
import avicit.form.dataproduct.work.dto.DpWorkItemView;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 标注任务应用服务：创建、发布（生成工作项）、关闭。
 */
@DS("lcqd")
@Service("dpTaskService")
public class DpTaskService {

    private static final Set<String> CLAIM_MODES = new HashSet<String>(Arrays.asList("CLAIM", "ASSIGN"));
    private static final Set<String> REVIEW_MODES = new HashSet<String>(
            Arrays.asList("SINGLE", "DOUBLE", "PERCENT", "GOLD"));

    @Autowired
    private DpWorkDao workDao;

    @Autowired
    private DpDatasetDao datasetDao;

    @Autowired
    private DpSpecDao specDao;

    public DpPageResult<DpTask> page(String keyword, String status, String dataType,
                                     String taskType, Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpTask> items = workDao.selectTaskPage(keyword, status, dataType, taskType,
                DpPageParam.offset(num, size), size);
        long total = workDao.countTask(keyword, status, dataType, taskType);
        return DpPageResult.of(items, total, num, size);
    }

    public List<Map<String, Object>> typeSummary(String keyword, String status, String dataType) {
        return workDao.selectTaskTypeSummary(keyword, status, dataType);
    }

    public DpTask detail(Long id) {
        return requireTask(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpTask create(DpTaskRequest request) {
        DpRequestContext.requireAdmin();
        if (request == null || isBlank(request.getTaskName())) {
            throw new DpBizException("DP-400-060", "任务名称不能为空");
        }
        if (request.getDatasetId() == null || request.getDatasetVersionId() == null) {
            throw new DpBizException("DP-400-061", "请选择数据集与数据集版本");
        }
        if (request.getTemplateId() == null) {
            throw new DpBizException("DP-400-062", "请选择标注模板");
        }
        DpDataset dataset = datasetDao.selectDatasetById(request.getDatasetId());
        if (dataset == null) {
            throw new DpBizException("DP-404-030", "数据集不存在");
        }
        DpDatasetVersion version = datasetDao.selectVersionById(request.getDatasetVersionId());
        if (version == null || !dataset.getId().equals(version.getDatasetId())) {
            throw new DpBizException("DP-404-031", "数据集版本不存在");
        }
        if (!"FROZEN".equals(version.getStatus())) {
            throw new DpBizException("DP-409-050", "只有已冻结的数据集版本可用于任务");
        }
        DpTemplate template = specDao.selectTemplateById(request.getTemplateId());
        if (template == null) {
            throw new DpBizException("DP-404-032", "标注模板不存在");
        }
        if (!"PUBLISHED".equals(template.getStatus())) {
            throw new DpBizException("DP-409-051", "只有已发布的模板可用于任务");
        }
        if (!dataset.getDataType().equals(template.getDataType())) {
            throw new DpBizException("DP-400-063", "模板数据类型与数据集不一致");
        }
        DpGuideline guideline = null;
        if (request.getGuidelineId() != null) {
            guideline = specDao.selectGuidelineById(request.getGuidelineId());
            if (guideline == null || !template.getId().equals(guideline.getTemplateId())) {
                throw new DpBizException("DP-404-033", "标注规范不存在或不属于该模板");
            }
            if (!"PUBLISHED".equals(guideline.getStatus())) {
                throw new DpBizException("DP-409-052", "只有已发布的规范可用于任务");
            }
        }

        String claimMode = isBlank(request.getClaimMode()) ? "CLAIM" : request.getClaimMode();
        if (!CLAIM_MODES.contains(claimMode)) {
            throw new DpBizException("DP-400-064", "领取模式仅支持 CLAIM/ASSIGN");
        }
        String reviewMode = isBlank(request.getReviewMode()) ? "SINGLE" : request.getReviewMode();
        if (!REVIEW_MODES.contains(reviewMode)) {
            throw new DpBizException("DP-400-065", "复核模式仅支持 SINGLE/DOUBLE/PERCENT/GOLD");
        }

        String code = isBlank(request.getTaskCode())
                ? DpCodeUtil.next("TK") : request.getTaskCode().trim();
        if (workDao.countTaskCode(code) > 0) {
            throw new DpBizException("DP-409-053", "任务编码已存在：" + code);
        }

        BigDecimal price = request.getPricePerItem() == null ? BigDecimal.ZERO : request.getPricePerItem();
        BigDecimal point = request.getPointPerItem() == null ? BigDecimal.ONE : request.getPointPerItem();

        DpTask task = new DpTask();
        task.setTaskCode(code);
        task.setTaskName(request.getTaskName().trim());
        task.setDatasetId(dataset.getId());
        task.setDatasetVersionId(version.getId());
        task.setTemplateId(template.getId());
        task.setTemplateVersion(template.getVersionNo());
        if (guideline != null) {
            task.setGuidelineId(guideline.getId());
            task.setGuidelineVersion(guideline.getVersionNo());
        }
        task.setPublisherId(DpRequestContext.currentUserId());
        task.setPublisherName(DpRequestContext.currentUserName());
        task.setDataType(dataset.getDataType());
        task.setTaskType(template.getTaskType());
        task.setDifficulty(isBlank(request.getDifficulty()) ? "NORMAL" : request.getDifficulty());
        task.setDescription(request.getDescription());
        task.setRequirement(request.getRequirement());
        task.setPricePerItem(price);
        task.setPointPerItem(point);
        task.setTotalBudget(BigDecimal.ZERO);
        task.setQuotaPerUser(request.getQuotaPerUser() == null ? 0L : request.getQuotaPerUser());
        task.setClaimMode(claimMode);
        task.setReviewMode(reviewMode);
        task.setReviewPercent(request.getReviewPercent() == null
                ? BigDecimal.ZERO : request.getReviewPercent());
        task.setMinAnnotators(request.getMinAnnotators() == null ? 1 : request.getMinAnnotators());
        task.setStartTime(parseDate(request.getStartTime()));
        task.setDeadline(parseDate(request.getDeadline()));
        task.setStatus("DRAFT");
        task.setCreateBy(DpRequestContext.currentUserId());
        workDao.insertTask(task);
        return workDao.selectTaskById(task.getId());
    }

    /**
     * 发布任务：按冻结版本样本生成工作项（逐条幂等插入），最后置为 PUBLISHED。
     */
    @Transactional(rollbackFor = Exception.class)
    public DpTask publish(Long id) {
        DpRequestContext.requireAdmin();
        DpTask task = requireTask(id);
        if (!"DRAFT".equals(task.getStatus())) {
            throw new DpBizException("DP-409-054", "只有草稿任务可以发布");
        }
        List<DpVersionItemView> versionItems = datasetDao.selectVersionItems(task.getDatasetVersionId());
        if (versionItems == null || versionItems.isEmpty()) {
            throw new DpBizException("DP-400-066", "数据集版本没有样本，无法发布任务");
        }
        int slots = task.getMinAnnotators() == null ? 1 : Math.max(1, task.getMinAnnotators());
        if ("DOUBLE".equals(task.getReviewMode()) && slots < 2) {
            slots = 2;
        }
        for (DpVersionItemView item : versionItems) {
            for (int slot = 1; slot <= slots; slot++) {
                DpWorkItem workItem = new DpWorkItem();
                workItem.setTaskId(id);
                workItem.setItemId(item.getItemId());
                workItem.setItemVersionId(item.getItemVersionId());
                workItem.setItemNo(item.getItemNo());
                workItem.setAnnotatorSlot(slot);
                workDao.insertWorkItem(workItem);
            }
        }
        workDao.refreshTaskCounters(id);
        workDao.publishTask(id, DpRequestContext.currentUserId());
        return workDao.selectTaskById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpTask close(Long id) {
        DpRequestContext.requireAdmin();
        DpTask task = requireTask(id);
        if ("CLOSED".equals(task.getStatus()) || "COMPLETED".equals(task.getStatus())) {
            throw new DpBizException("DP-409-056", "任务已结束，不能再次关闭");
        }
        workDao.updateTaskStatus(id, "CLOSED", DpRequestContext.currentUserId());
        return workDao.selectTaskById(id);
    }

    public DpPageResult<DpWorkItemView> workItems(Long taskId, String status,
                                                  Integer pageNum, Integer pageSize) {
        requireTask(taskId);
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpWorkItemView> items = workDao.selectTaskWorkItemsPage(taskId, status,
                DpPageParam.offset(num, size), size);
        long total = workDao.countTaskWorkItems(taskId, status);
        return DpPageResult.of(items, total, num, size);
    }

    // ---------------------------------------------------------------

    private DpTask requireTask(Long id) {
        DpTask task = workDao.selectTaskById(id);
        if (task == null) {
            throw new DpBizException("DP-404-034", "任务不存在");
        }
        return task;
    }

    private Date parseDate(String value) {
        if (isBlank(value)) {
            return null;
        }
        String text = value.trim().replace('T', ' ');
        String[] patterns = {"yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd"};
        for (String pattern : patterns) {
            try {
                return new SimpleDateFormat(pattern).parse(text);
            } catch (ParseException ignored) {
                // try next pattern
            }
        }
        throw new DpBizException("DP-400-067", "时间格式不正确：" + value);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
