package avicit.form.dataproduct.governance.application;

import avicit.form.dataproduct.common.api.DpPageParam;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.common.exception.DpBizException;
import avicit.form.dataproduct.common.util.DpCodeUtil;
import avicit.form.dataproduct.governance.dao.DpGovernanceDao;
import avicit.form.dataproduct.governance.domain.DpFeedback;
import avicit.form.dataproduct.governance.domain.DpFeedbackCluster;
import avicit.form.dataproduct.governance.dto.DpFeedbackRequest;
import avicit.form.dataproduct.governance.dto.DpFeedbackTriageRequest;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 反馈治理应用服务：badcase 收集、分诊、聚类、转补标，以及血缘与审计查询。
 */
@DS("lcqd")
@Service("dpFeedbackService")
public class DpFeedbackService {

    private static final Set<String> SOURCE_TYPES = new HashSet<String>(
            Arrays.asList("AGENT", "CHATBI", "RAG", "USER"));
    private static final Set<String> SEVERITIES = new HashSet<String>(
            Arrays.asList("LOW", "NORMAL", "HIGH"));

    @Autowired
    private DpGovernanceDao governanceDao;

    // ---------------------------------------------------------------
    // 反馈
    // ---------------------------------------------------------------

    public DpPageResult<DpFeedback> page(String keyword, String status, String sourceType,
                                         String severity, Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<DpFeedback> items = governanceDao.selectFeedbackPage(keyword, status, sourceType, severity,
                DpPageParam.offset(num, size), size);
        long total = governanceDao.countFeedback(keyword, status, sourceType, severity);
        return DpPageResult.of(items, total, num, size);
    }

    public DpFeedback detail(Long id) {
        return requireFeedback(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpFeedback create(DpFeedbackRequest request) {
        if (request == null || isBlank(request.getTitle())) {
            throw new DpBizException("DP-400-100", "反馈标题不能为空");
        }
        String sourceType = isBlank(request.getSourceType()) ? "USER" : request.getSourceType();
        if (!SOURCE_TYPES.contains(sourceType)) {
            throw new DpBizException("DP-400-101", "来源仅支持 AGENT/CHATBI/RAG/USER");
        }
        String severity = isBlank(request.getSeverity()) ? "NORMAL" : request.getSeverity();
        if (!SEVERITIES.contains(severity)) {
            throw new DpBizException("DP-400-102", "严重程度仅支持 LOW/NORMAL/HIGH");
        }

        DpFeedback feedback = new DpFeedback();
        feedback.setTitle(request.getTitle().trim());
        feedback.setContent(request.getContent());
        feedback.setSourceType(sourceType);
        feedback.setSourceRef(request.getSourceRef());
        feedback.setSeverity(severity);
        feedback.setReleaseId(request.getReleaseId());
        feedback.setDatasetId(request.getDatasetId());
        feedback.setWorkItemId(request.getWorkItemId());
        feedback.setEvalCaseId(request.getEvalCaseId());
        feedback.setStatus("OPEN");
        feedback.setCreateBy(DpRequestContext.currentUserId());
        governanceDao.insertFeedback(feedback);
        audit("FEEDBACK", "CREATE", "DP_FEEDBACK", String.valueOf(feedback.getId()), feedback.getTitle());
        return governanceDao.selectFeedbackById(feedback.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, DpFeedbackRequest request) {
        DpFeedback feedback = requireFeedback(id);
        if (request == null) {
            throw new DpBizException("DP-400-103", "请求体不能为空");
        }
        feedback.setTitle(isBlank(request.getTitle()) ? feedback.getTitle() : request.getTitle().trim());
        feedback.setContent(request.getContent() == null ? feedback.getContent() : request.getContent());
        if (request.getSeverity() != null) {
            if (!SEVERITIES.contains(request.getSeverity())) {
                throw new DpBizException("DP-400-102", "严重程度仅支持 LOW/NORMAL/HIGH");
            }
            feedback.setSeverity(request.getSeverity());
        }
        feedback.setUpdateBy(DpRequestContext.currentUserId());
        governanceDao.updateFeedback(feedback);
        audit("FEEDBACK", "UPDATE", "DP_FEEDBACK", String.valueOf(id), feedback.getTitle());
    }

    /**
     * 分诊：定根因、入聚类、转补标任务。
     */
    @Transactional(rollbackFor = Exception.class)
    public DpFeedback triage(Long id, DpFeedbackTriageRequest request) {
        if (request == null || isBlank(request.getRootCause())) {
            throw new DpBizException("DP-400-104", "分诊必须指定根因");
        }
        DpFeedback feedback = requireFeedback(id);
        if ("CLOSED".equals(feedback.getStatus())) {
            throw new DpBizException("DP-409-090", "已关闭的反馈不能分诊");
        }
        if (request.getClusterId() != null) {
            DpFeedbackCluster cluster = governanceDao.selectClusterById(request.getClusterId());
            if (cluster == null) {
                throw new DpBizException("DP-404-060", "反馈聚类不存在");
            }
            feedback.setClusterId(cluster.getId());
            feedback.setRootCause(request.getRootCause());
        } else {
            feedback.setRootCause(request.getRootCause());
        }
        if (request.getLinkedTaskId() != null) {
            feedback.setLinkedTaskId(request.getLinkedTaskId());
        }
        feedback.setStatus("TRIAGED");
        feedback.setUpdateBy(DpRequestContext.currentUserId());
        governanceDao.updateFeedback(feedback);
        if (feedback.getClusterId() != null) {
            governanceDao.refreshClusterSize(feedback.getClusterId());
        }
        audit("FEEDBACK", "TRIAGE", "DP_FEEDBACK", String.valueOf(id),
                "rootCause=" + request.getRootCause() + ";task=" + request.getLinkedTaskId());
        return governanceDao.selectFeedbackById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpFeedback fix(Long id) {
        DpFeedback feedback = requireFeedback(id);
        if (!"TRIAGED".equals(feedback.getStatus())) {
            throw new DpBizException("DP-409-091", "只有已分诊的反馈可以标记修复");
        }
        feedback.setUpdateBy(DpRequestContext.currentUserId());
        governanceDao.updateFeedbackStatus(id, "FIXED", DpRequestContext.currentUserId());
        audit("FEEDBACK", "FIX", "DP_FEEDBACK", String.valueOf(id), feedback.getTitle());
        return governanceDao.selectFeedbackById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public DpFeedback close(Long id) {
        DpFeedback feedback = requireFeedback(id);
        if ("CLOSED".equals(feedback.getStatus())) {
            throw new DpBizException("DP-409-092", "反馈已关闭");
        }
        governanceDao.updateFeedbackStatus(id, "CLOSED", DpRequestContext.currentUserId());
        audit("FEEDBACK", "CLOSE", "DP_FEEDBACK", String.valueOf(id), feedback.getTitle());
        return governanceDao.selectFeedbackById(id);
    }

    // ---------------------------------------------------------------
    // 聚类
    // ---------------------------------------------------------------

    public List<DpFeedbackCluster> clusters() {
        return governanceDao.selectClusters();
    }

    @Transactional(rollbackFor = Exception.class)
    public DpFeedbackCluster createCluster(String title, String rootCause) {
        if (isBlank(title)) {
            throw new DpBizException("DP-400-105", "聚类标题不能为空");
        }
        String code = DpCodeUtil.next("CL");
        if (governanceDao.countClusterCode(code) > 0) {
            throw new DpBizException("DP-409-093", "聚类编码冲突，请重试");
        }
        DpFeedbackCluster cluster = new DpFeedbackCluster();
        cluster.setClusterCode(code);
        cluster.setTitle(title.trim());
        cluster.setRootCause(rootCause);
        governanceDao.insertCluster(cluster);
        audit("FEEDBACK", "CLUSTER", "DP_FEEDBACK_CLUSTER", String.valueOf(cluster.getId()), title);
        return governanceDao.selectClusterById(cluster.getId());
    }

    // ---------------------------------------------------------------
    // 血缘 / 审计
    // ---------------------------------------------------------------

    public DpPageResult<Map<String, Object>> lineage(String srcType, String srcId,
                                                     String dstType, String dstId,
                                                     Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<Map<String, Object>> items = governanceDao.selectLineagePage(srcType, srcId, dstType, dstId,
                DpPageParam.offset(num, size), size);
        long total = governanceDao.countLineage(srcType, srcId, dstType, dstId);
        return DpPageResult.of(items, total, num, size);
    }

    public DpPageResult<Map<String, Object>> auditPage(String module, String action,
                                                       Integer pageNum, Integer pageSize) {
        int num = DpPageParam.pageNum(pageNum);
        int size = DpPageParam.pageSize(pageSize);
        List<Map<String, Object>> items = governanceDao.selectAuditPage(module, action,
                DpPageParam.offset(num, size), size);
        long total = governanceDao.countAudit(module, action);
        return DpPageResult.of(items, total, num, size);
    }

    public void audit(String module, String action, String bizType, String bizId, String detail) {
        governanceDao.insertAudit(module, action, bizType, bizId, detail,
                DpRequestContext.currentUserId(), DpRequestContext.currentUserName(), null);
    }

    // ---------------------------------------------------------------

    private DpFeedback requireFeedback(Long id) {
        DpFeedback feedback = governanceDao.selectFeedbackById(id);
        if (feedback == null) {
            throw new DpBizException("DP-404-061", "反馈不存在");
        }
        return feedback;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
