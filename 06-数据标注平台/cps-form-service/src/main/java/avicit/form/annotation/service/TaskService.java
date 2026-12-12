package avicit.form.annotation.service;

import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.CodeUtil;
import avicit.form.annotation.common.PageParam;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dao.DatasetDao;
import avicit.form.annotation.dao.TaskDao;
import avicit.form.annotation.dao.TemplateDao;
import avicit.form.annotation.dto.TaskRequest;
import avicit.form.annotation.dto.WorkloadItem;
import avicit.form.annotation.entity.AnDataset;
import avicit.form.annotation.entity.AnDatasetItem;
import avicit.form.annotation.entity.AnTask;
import avicit.form.annotation.entity.AnTaskItem;
import avicit.form.annotation.entity.AnTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务服务：发布、领取、监控、验收。
 *
 * <p>领取的关键是并发安全：先取 N 个 PENDING 任务包 ID，再逐条执行
 * {@code UPDATE ... WHERE STATUS='PENDING'}，只有影响行数为 1 才算领取成功，
 * 因此不需要应用层锁，也不会超发。</p>
 */
@DS("lcqd")
@Service("antaskService")
public class TaskService {

    @Autowired
    private TaskDao taskDao;

    @Autowired
    private TemplateDao templateDao;

    @Autowired
    private DatasetDao datasetDao;

    @Autowired
    private WalletService walletService;

    @Autowired
    private LogService logService;

    public PageResult<AnTask> market(String keyword, String dataType, Integer pageNum, Integer pageSize) {
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnTask> rows = taskDao.selectMarket(keyword, dataType, PageParam.offset(num, size), size);
        return new PageResult<AnTask>(rows, taskDao.countMarket(keyword, dataType), num, size);
    }

    public PageResult<AnTask> page(String keyword, String status, boolean mine,
                                   Integer pageNum, Integer pageSize) {
        String publisherId = mine ? RequestContext.currentOperator() : null;
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnTask> rows = taskDao.selectPage(keyword, status, publisherId,
                PageParam.offset(num, size), size);
        return new PageResult<AnTask>(rows, taskDao.countPage(keyword, status, publisherId), num, size);
    }

    public AnTask detail(Long id) {
        AnTask task = taskDao.selectById(id);
        if (task == null) {
            throw new BizException("任务不存在或已删除");
        }
        return task;
    }

    @Transactional(rollbackFor = Exception.class)
    public AnTask create(TaskRequest request) {
        RequestContext.requireAdmin();
        if (request == null || isBlank(request.getTaskName())) {
            throw new BizException("任务名称不能为空");
        }
        if (request.getTemplateId() == null || request.getDatasetId() == null) {
            throw new BizException("请选择标注模板与数据集");
        }

        AnTemplate template = templateDao.selectById(request.getTemplateId());
        if (template == null) {
            throw new BizException("模板不存在");
        }
        if (!"PUBLISHED".equals(template.getStatus())) {
            throw new BizException("模板尚未发布，不能用于任务");
        }
        AnDataset dataset = datasetDao.selectById(request.getDatasetId());
        if (dataset == null) {
            throw new BizException("数据集不存在");
        }
        if (!"ENABLED".equals(dataset.getStatus())) {
            throw new BizException("数据集已停用");
        }
        if (!template.getDataType().equals(dataset.getDataType())) {
            throw new BizException("模板（" + template.getDataType() + "）与数据集（"
                    + dataset.getDataType() + "）的数据类型不一致");
        }

        List<AnDatasetItem> items = resolveItems(request, dataset.getId());
        if (items.isEmpty()) {
            throw new BizException("数据集中没有可用样本");
        }

        BigDecimal price = nvl(request.getPricePerItem());
        BigDecimal point = request.getPointPerItem() == null ? BigDecimal.ONE : request.getPointPerItem();

        AnTask task = new AnTask();
        task.setTaskCode(CodeUtil.next("TASK"));
        task.setTaskName(request.getTaskName().trim());
        task.setTemplateId(template.getId());
        task.setDatasetId(dataset.getId());
        task.setDatasetVersion(dataset.getVersionNo() == null ? 1 : dataset.getVersionNo());
        task.setPublisherId(RequestContext.currentOperator());
        task.setPublisherName(RequestContext.currentOperatorName());
        task.setDataType(template.getDataType());
        task.setTaskType(template.getTaskType());
        task.setDifficulty(isBlank(request.getDifficulty()) ? "NORMAL" : request.getDifficulty());
        task.setDescription(request.getDescription());
        task.setRequirement(request.getRequirement());
        task.setPricePerItem(price);
        task.setPointPerItem(point);
        task.setTotalBudget(price.multiply(BigDecimal.valueOf(items.size())));
        task.setQuotaPerUser(request.getQuotaPerUser() == null ? 0 : Math.max(0, request.getQuotaPerUser()));
        task.setClaimMode(isBlank(request.getClaimMode()) ? "CLAIM" : request.getClaimMode());
        task.setStartTime(request.getStartTime());
        task.setDeadline(request.getDeadline());
        task.setStatus("DRAFT");
        task.setRemark(request.getRemark());
        task.setCreateBy(RequestContext.currentOperator());
        taskDao.insert(task);

        int seq = 1;
        for (AnDatasetItem datasetItem : items) {
            AnTaskItem taskItem = new AnTaskItem();
            taskItem.setTaskId(task.getId());
            taskItem.setDatasetItemId(datasetItem.getId());
            taskItem.setItemNo(seq++);
            taskItem.setStatus("PENDING");
            taskItem.setPriceAmount(price);
            taskItem.setPointAmount(point);
            taskDao.insertItem(taskItem);
        }
        taskDao.refreshCounters(task.getId());

        logService.record("TASK", "CREATE", "TASK", task.getId(),
                task.getTaskName() + "，样本 " + items.size() + " 个");
        return detail(task.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, TaskRequest request) {
        RequestContext.requireAdmin();
        AnTask exists = detail(id);
        if (!"DRAFT".equals(exists.getStatus())) {
            throw new BizException("只有草稿状态的任务可以编辑");
        }
        BigDecimal price = request.getPricePerItem() == null
                ? exists.getPricePerItem() : request.getPricePerItem();
        BigDecimal point = request.getPointPerItem() == null
                ? exists.getPointPerItem() : request.getPointPerItem();

        exists.setTaskName(isBlank(request.getTaskName()) ? exists.getTaskName() : request.getTaskName().trim());
        exists.setDifficulty(isBlank(request.getDifficulty()) ? exists.getDifficulty() : request.getDifficulty());
        exists.setDescription(request.getDescription() == null ? exists.getDescription() : request.getDescription());
        exists.setRequirement(request.getRequirement() == null ? exists.getRequirement() : request.getRequirement());
        exists.setPricePerItem(price);
        exists.setPointPerItem(point);
        exists.setTotalBudget(price.multiply(BigDecimal.valueOf(exists.getTotalItems() == null ? 0 : exists.getTotalItems())));
        exists.setQuotaPerUser(request.getQuotaPerUser() == null
                ? exists.getQuotaPerUser() : request.getQuotaPerUser());
        exists.setClaimMode(isBlank(request.getClaimMode()) ? exists.getClaimMode() : request.getClaimMode());
        exists.setStartTime(request.getStartTime() == null ? exists.getStartTime() : request.getStartTime());
        exists.setDeadline(request.getDeadline() == null ? exists.getDeadline() : request.getDeadline());
        exists.setRemark(request.getRemark() == null ? exists.getRemark() : request.getRemark());
        exists.setUpdateBy(RequestContext.currentOperator());

        taskDao.update(exists);
        taskDao.updateItemAmounts(id, price, point);
        logService.record("TASK", "UPDATE", "TASK", id, exists.getTaskName());
    }

    @Transactional(rollbackFor = Exception.class)
    public void publish(Long id) {
        RequestContext.requireAdmin();
        AnTask task = detail(id);
        if (!"DRAFT".equals(task.getStatus())) {
            throw new BizException("只有草稿任务可以发布");
        }
        if (task.getTotalItems() == null || task.getTotalItems() <= 0) {
            throw new BizException("任务没有任务包，无法发布");
        }
        taskDao.publish(id, RequestContext.currentOperator());
        templateDao.updateUseCount(task.getTemplateId(), 1);
        logService.record("TASK", "PUBLISH", "TASK", id, task.getTaskName());
    }

    @Transactional(rollbackFor = Exception.class)
    public void close(Long id) {
        RequestContext.requireAdmin();
        AnTask task = detail(id);
        if ("CLOSED".equals(task.getStatus()) || "COMPLETED".equals(task.getStatus())) {
            throw new BizException("任务已结束，无需关闭");
        }
        taskDao.updateStatus(id, "CLOSED", RequestContext.currentOperator());
        logService.record("TASK", "CLOSE", "TASK", id, task.getTaskName());
    }

    /** 标注员工作负载：待标注、待质检、已通过、驳回、合计。 */
    public List<WorkloadItem> workload(String assigneeId) {
        RequestContext.requireAdmin();
        return taskDao.selectWorkload(assigneeId);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> assign(Long id, String userId, String userName, Integer count) {
        RequestContext.requireAdmin();
        if (userId == null || userId.trim().isEmpty()) {
            throw new BizException("请指定标注员");
        }
        String assignee = userId.trim();
        String assigneeName = userName == null || userName.trim().isEmpty() ? assignee : userName.trim();
        AnTask task = detail(id);
        if (!"PUBLISHED".equals(task.getStatus()) && !"IN_PROGRESS".equals(task.getStatus())) {
            throw new BizException("该任务当前不可指派（状态：" + task.getStatus() + "）");
        }
        if (task.getDeadline() != null && task.getDeadline().before(new Date())) {
            throw new BizException("任务已超过截止时间");
        }
        int wanted = count == null ? 1 : Math.max(1, Math.min(count, 5));
        List<Long> pendingIds = taskDao.selectPendingItemIds(id, wanted);
        if (pendingIds.isEmpty()) {
            throw new BizException("没有可指派的待领取任务包");
        }
        int assigned = 0;
        Long firstItemId = null;
        for (Long itemId : pendingIds) {
            int affected = taskDao.claimItem(itemId, assignee, assigneeName);
            if (affected > 0) {
                assigned++;
                if (firstItemId == null) {
                    firstItemId = itemId;
                }
            }
        }
        if (assigned == 0) {
            throw new BizException("指派失败，任务包状态已变化");
        }
        taskDao.refreshCounters(id);
        if ("PUBLISHED".equals(task.getStatus())) {
            taskDao.updateStatus(id, "IN_PROGRESS", "system");
        }
        walletService.ensureAccount(assignee, assigneeName);
        walletService.ensureMember(assignee, assigneeName);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("assigned", assigned);
        result.put("taskId", id);
        result.put("assigneeId", assignee);
        result.put("firstItemId", firstItemId);
        return result;
    }

    /**
     * 领取任务包。
     *
     * @param count 期望领取数量（1~5），受每人配额约束
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> claim(Long id, Integer count) {
        String userId = RequestContext.currentOperator();
        if ("anonymous".equals(userId)) {
            throw new BizException("未获取到当前用户身份，无法领取");
        }
        String userName = RequestContext.currentOperatorName();
        AnTask task = detail(id);
        if (!"PUBLISHED".equals(task.getStatus()) && !"IN_PROGRESS".equals(task.getStatus())) {
            throw new BizException("该任务当前不可领取（状态：" + task.getStatus() + "）");
        }
        if (task.getDeadline() != null && task.getDeadline().before(new Date())) {
            throw new BizException("任务已超过截止时间");
        }

        int wanted = count == null ? 1 : Math.max(1, Math.min(count, 5));
        int quota = task.getQuotaPerUser() == null ? 0 : task.getQuotaPerUser();
        if (quota > 0) {
            int mine = taskDao.countUserItems(id, userId);
            if (mine >= quota) {
                throw new BizException("你已领取 " + mine + " 个，达到每人上限 " + quota + " 个");
            }
            wanted = Math.min(wanted, quota - mine);
        }

        List<Long> pendingIds = taskDao.selectPendingItemIds(id, wanted);
        if (pendingIds.isEmpty()) {
            throw new BizException("任务包已被领完，请刷新后再试");
        }
        int claimed = 0;
        Long firstItemId = null;
        for (Long itemId : pendingIds) {
            int affected = taskDao.claimItem(itemId, userId, userName);
            if (affected > 0) {
                claimed++;
                if (firstItemId == null) {
                    firstItemId = itemId;
                }
            }
        }
        if (claimed == 0) {
            throw new BizException("手慢了，任务包刚被其他标注员领走");
        }

        taskDao.refreshCounters(id);
        if ("PUBLISHED".equals(task.getStatus())) {
            taskDao.updateStatus(id, "IN_PROGRESS", "system");
        }
        walletService.ensureAccount(userId, userName);
        walletService.ensureMember(userId, userName);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("claimed", claimed);
        result.put("taskId", id);
        result.put("firstItemId", firstItemId);
        result.put("message", "领取成功，已进入「我的任务」");
        return result;
    }

    public PageResult<AnTaskItem> items(Long taskId, String status, String assigneeId,
                                        Integer pageNum, Integer pageSize) {
        detail(taskId);
        int num = PageParam.pageNum(pageNum);
        int size = PageParam.pageSize(pageSize);
        List<AnTaskItem> rows = taskDao.selectItemsPage(taskId, status, assigneeId,
                PageParam.offset(num, size), size);
        return new PageResult<AnTaskItem>(rows, taskDao.countItems(taskId, status, assigneeId), num, size);
    }

    public List<Map<String, Object>> myTasks() {
        return taskDao.selectMyTasks(RequestContext.currentOperator());
    }

    /**
     * 验收：质检通过的任务包 → 已验收，并逐条记积分；全部验收后任务自动完成。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> accept(Long id) {
        RequestContext.requireAdmin();
        AnTask task = detail(id);
        if ("CLOSED".equals(task.getStatus())) {
            throw new BizException("任务已关闭，不能验收");
        }
        List<AnTaskItem> passed = taskDao.selectItemsForAccept(id);
        if (passed.isEmpty()) {
            throw new BizException("没有「质检通过」待验收的任务包");
        }

        int affected = taskDao.acceptItems(id, RequestContext.currentOperator());
        BigDecimal points = BigDecimal.ZERO;
        BigDecimal amount = BigDecimal.ZERO;
        for (AnTaskItem item : passed) {
            BigDecimal itemPoint = item.getPointAmount() == null ? BigDecimal.ZERO : item.getPointAmount();
            BigDecimal itemPrice = item.getPriceAmount() == null ? BigDecimal.ZERO : item.getPriceAmount();
            points = points.add(itemPoint);
            amount = amount.add(itemPrice);
            walletService.earn(item.getAssigneeId(), item.getAssigneeName(), itemPoint, item.getId(),
                    "任务验收：" + task.getTaskName() + " #" + item.getItemNo());
        }
        taskDao.refreshCounters(id);
        long accepted = taskDao.countItems(id, "ACCEPTED", null);
        if (task.getTotalItems() != null && accepted >= task.getTotalItems()) {
            taskDao.updateStatus(id, "COMPLETED", RequestContext.currentOperator());
        }
        logService.record("TASK", "ACCEPT", "TASK", id,
                "验收 " + affected + " 个任务包，发放积分 " + points);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("accepted", affected);
        result.put("points", points);
        result.put("amount", amount);
        return result;
    }

    // ---------------------------------------------------------------

    private List<AnDatasetItem> resolveItems(TaskRequest request, Long datasetId) {
        List<Long> ids = request.getItemIds();
        if (ids != null && !ids.isEmpty()) {
            List<AnDatasetItem> items = datasetDao.selectItemsByIds(ids);
            if (items.size() != ids.size()) {
                throw new BizException("部分样本不存在，请刷新后重选");
            }
            for (AnDatasetItem item : items) {
                if (!datasetId.equals(item.getDatasetId())) {
                    throw new BizException("样本 #" + item.getItemNo() + " 不属于所选数据集");
                }
            }
            return items;
        }
        return datasetDao.selectItemsByDataset(datasetId);
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
