package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.QualityCheckTaskDao;
import avicit.form.datagovernance.entity.QualityCheckTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 质量检查任务服务
 * 管理检查任务的创建、进度更新、查询
 */
@Service
@DS("lcqd")
public class QualityCheckTaskService {

    private static final Logger log = LoggerFactory.getLogger(QualityCheckTaskService.class);

    /** 范围类型：由监控条目驱动（与 QualityCheckService 保持同一取值） */
    private static final String SCOPE_TYPE_MONITOR_CONFIG = "MONITOR_CONFIG";

    /** 范围来源：监控条目驱动 */
    private static final String SCOPE_SOURCE_MONITOR_CONFIG = "MONITOR_CONFIG";

    /** 缺省超时阈值（分钟），用于僵尸任务回收 */
    private static final int DEFAULT_TIMEOUT_MINUTES = 120;

    /**
     * 已请求终止的任务 ID 集合（P1-7）。
     *
     * <p>内存态即可：终止是"当前运行中的任务"语义，进程重启后不存在运行中的任务，
     * 无需持久化。用 ConcurrentHashMap 保证异步线程可见性。</p>
     */
    private final Set<Long> cancelledTaskIds = ConcurrentHashMap.newKeySet();

    @Autowired
    private QualityCheckTaskDao qualityCheckTaskDao;

    /**
     * 创建Task。
     *
     * @return Long 影响行数或计数
     */
    public Long createTask(String taskName, String checkMode, String scopeType,
                            String scopeConfig, String ruleConfig,
                            int totalRules, int totalTables, String operator) {
        return createTask(taskName, checkMode, scopeType, scopeConfig, ruleConfig,
                totalRules, totalTables, operator, null);
    }

    /**
     * 创建检查任务（P1-5：支持记录范围来源）。
     *
     * @param scopeSource    范围来源：MONITOR_CONFIG(监控条目驱动) / MANUAL / ALL；
     *                       为空时按 scopeType 推导
     * @param totalRules     规则总数
     * @param totalTables    覆盖表数
     * @param operator       操作人
     * @param scopeConfig    范围配置（MONITOR_CONFIG 下可为空，范围在执行期解析）
     * @return 新建任务 ID
     */
    public Long createTask(String taskName, String checkMode, String scopeType,
                            String scopeConfig, String ruleConfig,
                            int totalRules, int totalTables, String operator,
                            String scopeSource) {
        QualityCheckTask task = new QualityCheckTask();
        task.setTaskName(taskName);
        task.setCheckMode(checkMode);
        task.setScopeType(scopeType);
        task.setScopeConfig(scopeConfig);
        task.setRuleConfig(ruleConfig);
        task.setTotalRules((long) totalRules);
        task.setTotalTables((long) totalTables);
        task.setOperator(operator);
        task.setScopeSource(scopeSource != null ? scopeSource : deriveScopeSource(scopeType));
        qualityCheckTaskDao.insert(task);
        Long id = task.getId();
        if (id == null) {
            log.warn("插入任务后未获取到 ID，使用默认值");
            return 0L;
        }
        log.info("创建检查任务: id={}, mode={}, scope={}, scopeSource={}, rules={}",
                id, checkMode, scopeType, task.getScopeSource(), totalRules);
        return id;
    }

    /**
     * 由范围类型推导范围来源（P1-5）。
     *
     * @param scopeType 范围类型
     * @return MONITOR_CONFIG / ALL / MANUAL
     */
    private String deriveScopeSource(String scopeType) {
        if (SCOPE_TYPE_MONITOR_CONFIG.equals(scopeType)) {
            return SCOPE_SOURCE_MONITOR_CONFIG;
        }
        return "ALL".equals(scopeType) ? "ALL" : "MANUAL";
    }

    /**
     * 回收僵尸任务（P1-6）。
     *
     * <p>把超过超时阈值仍停留在 RUNNING 的任务置为 FAILED。
     * 建议在创建新任务前调用，避免历史僵尸任务污染任务列表。</p>
     *
     * @return 本次回收的任务数
     */
    /**
     * 请求终止检查任务（P1-7）。
     *
     * <p>把 taskId 登记到内存终止集合，检查引擎在每条规则执行前检查该标记，
     * 命中则停止后续规则并放弃本次已收集问题的落库（避免"终止了却落了一半数据"）。
     * 终止为<b>规则粒度</b>——不会中断正在执行的单条规则，因此可能有秒级延迟。</p>
     *
     * @param taskId 任务 ID
     */
    public void requestCancel(Long taskId) {
        if (taskId != null) {
            cancelledTaskIds.add(taskId);
            log.warn("已请求终止检查任务: taskId={}", taskId);
        }
    }

    /**
     * 判断任务是否已被请求终止（P1-7）。
     *
     * @param taskId 任务 ID
     * @return true 表示已请求终止
     */
    public boolean isCancelled(Long taskId) {
        return taskId != null && cancelledTaskIds.contains(taskId);
    }

    /**
     * 清理终止标记（P1-7）。
     *
     * @param taskId 任务 ID
     */
    public void clearCancellation(Long taskId) {
        if (taskId != null) {
            cancelledTaskIds.remove(taskId);
        }
    }

    public int reclaimZombieTasks() {
        int n = qualityCheckTaskDao.reclaimZombieTasks(DEFAULT_TIMEOUT_MINUTES);
        if (n > 0) {
            log.warn("已回收僵尸检查任务 {} 个（超过 {} 分钟未结束）", n, DEFAULT_TIMEOUT_MINUTES);
        }
        return n;
    }

    public void updateProgress(Long taskId, int completedRules, int checkedTables, int issuesFound) {
        qualityCheckTaskDao.updateProgress(taskId, completedRules, checkedTables, issuesFound);
    }

    /** 按 ID 查询检查任务（异步检查轮询用） */
    public QualityCheckTask getTaskById(Long id) {
        if (id == null) return null;
        return qualityCheckTaskDao.findById(id);
    }

    /** 回填任务总数元数据（异步提交时未知，检查开始后调用） */
    public void updateTotalMeta(Long taskId, long totalRules, long totalTables) {
        if (taskId == null || taskId == 0L) return;
        qualityCheckTaskDao.updateTotalMeta(taskId, totalRules, totalTables);
    }

    public void finishTask(Long taskId, boolean success, String errorMsg) {
        String status = success ? "COMPLETED" : "FAILED";
        // ERROR_MSG 列 VARCHAR2(1000 BYTE)：先按 UTF-8 字节截断再绑定，
        // 避免超长字符串触发 Oracle LONG 绑定 ORA-01461 / 超长 ORA-12899
        String err = truncateUtf8(errorMsg, 1000);
        qualityCheckTaskDao.finish(taskId, status, err);
        log.info("任务完成: id={}, status={}, error={}", taskId, status, err);
    }

    /**
     * 标记任务失败（独立事务）。
     *
     * <p>背景：质量检查主流程是 {@code @Transactional}，异常时先 finishTask 再抛出，
     * 状态更新会随主事务一起回滚 → 任务永远停在 RUNNING，前端看不到失败原因。
     * 失败状态必须用独立事务落库。</p>
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void finishTaskInNewTx(Long taskId, boolean success, String errorMsg) {
        finishTask(taskId, success, errorMsg);
    }

    /** 按 UTF-8 字节数截断字符串（避免切断多字节字符） */
    private String truncateUtf8(String s, int maxBytes) {
        if (s == null) return null;
        byte[] bytes = s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (bytes.length <= maxBytes) return s;
        int end = 0, total = 0;
        while (end < bytes.length) {
            int len;
            byte b = bytes[end];
            if ((b & 0x80) == 0) len = 1;
            else if ((b & 0xE0) == 0xC0) len = 2;
            else if ((b & 0xF0) == 0xE0) len = 3;
            else len = 4;
            if (total + len > maxBytes) break;
            total += len;
            end += len;
        }
        return new String(bytes, 0, end, java.nio.charset.StandardCharsets.UTF_8);
    }

    /**
     * 获取TaskList。
     *
     * @param checkMode String 检查模式过滤（可空）
     * @param pageNum int
     * @param pageSize int
     *
     * @return Map<String, Object> 结果键值对
     */
    public Map<String, Object> getTaskList(String checkMode, int pageNum, int pageSize) {
        return getTaskList(checkMode, null, pageNum, pageSize);
    }

    /**
     * 获取任务列表（支持按状态过滤，2026-09-12 新增）。
     *
     * @param checkMode 检查模式过滤（可空）
     * @param status    任务状态过滤（可空）
     * @param pageNum   页码
     * @param pageSize  每页条数
     * @return 结果键值对（data / total / pageNum / pageSize）
     */
    public Map<String, Object> getTaskList(String checkMode, String status, int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<QualityCheckTask> list = qualityCheckTaskDao.findByPage(checkMode, status, offset, pageSize);
        int total = qualityCheckTaskDao.count(checkMode, status);
        Map<String, Object> result = new HashMap<>();
        result.put("data", list);
        result.put("total", total);
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        return result;
    }

    public QualityCheckTask getLatestCompleted() {
        return qualityCheckTaskDao.findLatestCompleted();
    }
}
