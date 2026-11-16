package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.AssetApprovalRequest;
import avicit.form.datagovernance.dao.AssetApprovalDao;
import avicit.form.datagovernance.entity.AssetApproval;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 资产审批 Service 实现
 *
 * <p>负责资产审批单的提交、更新、审批操作及待办/全量分页查询。</p>
 *
 * <p><b>注入的 DAO</b>：{@link AssetApprovalDao}。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
@Service
@DS("lcqd")
public class AssetApprovalServiceImpl implements IAssetApprovalService {

    private static final Logger log = LoggerFactory.getLogger(AssetApprovalServiceImpl.class);

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private AssetApprovalDao assetApprovalDao;

    /**
     * 提交资产审批申请
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetApproval submit(AssetApproval approval) {
        log.info("提交资产审批申请, businessObjectId={}, approvalType={}",
                approval.getBusinessObjectId(), approval.getApprovalType());
        if (approval.getApplyTime() == null || approval.getApplyTime().isEmpty()) {
            approval.setApplyTime(LocalDateTime.now().format(FMT));
        }
        if (approval.getApprovalStatus() == null || approval.getApprovalStatus().isEmpty()) {
            approval.setApprovalStatus("pending");
        }
        if (approval.getApprovalCode() == null || approval.getApprovalCode().isEmpty()) {
            approval.setApprovalCode("APPROVAL_" + System.currentTimeMillis());
        }
        Map<String, Object> params = convertToMap(null, approval);
        assetApprovalDao.insert(params);
        Long id = (Long) params.get("id");
        approval.setId(id);
        log.info("提交审批申请成功, id={}", id);
        return approval;
    }

    /**
     * 更新审批单
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, AssetApproval approval) {
        log.info("更新审批单, id={}", id);
        Map<String, Object> params = convertToMap(id, approval);
        assetApprovalDao.update(params);
    }

    /**
     * 审批操作（通过/驳回）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetApproval approve(Long id, AssetApprovalRequest request) {
        log.info("审批操作, id={}, action={}", id, request.getAction());
        AssetApproval exist = assetApprovalDao.findById(id);
        if (exist == null) {
            throw new DataGovernanceException("审批单不存在: " + id);
        }
        if (!"pending".equalsIgnoreCase(exist.getApprovalStatus())) {
            throw new DataGovernanceException("审批单已处理，不可重复审批: " + id);
        }
        String action = request.getAction();
        String status;
        if ("approve".equalsIgnoreCase(action)) {
            status = "approved";
        } else if ("reject".equalsIgnoreCase(action)) {
            status = "rejected";
        } else {
            throw new DataGovernanceException("非法的审批动作: " + action + "（仅支持 approve/reject）");
        }

        Map<String, Object> params = new HashMap<>();
        params.put("id", id);
        params.put("approvalStatus", status);
        params.put("approveComment", request.getComment());
        params.put("approveTime", LocalDateTime.now().format(FMT));
        assetApprovalDao.update(params);

        AssetApproval updated = assetApprovalDao.findById(id);
        return updated;
    }

    /**
     * 查询我的待办审批单（分页）
     *
     * <p>DAO 的 findTodo 返回全量待办列表，此处按内存分页封装。</p>
     */
    @Override
    public PageResult<AssetApproval> getTodo(Long approverUserId, Integer pageNum, Integer pageSize) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 20 : pageSize;
        if (approverUserId == null) {
            return new PageResult<>(Collections.emptyList(), 0, pn, ps);
        }
        List<AssetApproval> all = assetApprovalDao.findTodo(approverUserId);
        return paginateInMemory(all, pn, ps);
    }

    /**
     * 查询全部审批单（分页）
     */
    @Override
    public PageResult<AssetApproval> getAll(Integer pageNum, Integer pageSize) {
        int pn = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int ps = pageSize == null || pageSize < 1 ? 20 : pageSize;
        Map<String, Object> condition = new HashMap<>();
        int total = assetApprovalDao.selectCount(condition);
        int offset = (pn - 1) * ps;
        List<AssetApproval> list = assetApprovalDao.selectPage(offset, ps, condition);
        return new PageResult<>(list, total, pn, ps);
    }

    // ==================== 私有转换方法 ====================

    /**
     * 将审批单实体转换为 DAO 参数 Map
     *
     * @param id        审批单主键（更新时传入，新增时传 null）
     * @param approval  审批单实体
     */
    private Map<String, Object> convertToMap(Long id, AssetApproval approval) {
        Map<String, Object> params = new HashMap<>();
        if (id != null) {
            params.put("id", id);
        } else if (approval.getId() != null) {
            params.put("id", approval.getId());
        }
        params.put("approvalCode", approval.getApprovalCode());
        params.put("approvalType", approval.getApprovalType());
        params.put("businessObjectId", approval.getBusinessObjectId());
        params.put("businessObjectName", approval.getBusinessObjectName());
        params.put("applicantUserId", approval.getApplicantUserId());
        params.put("applicantUserName", approval.getApplicantUserName());
        params.put("applicantDeptId", approval.getApplicantDeptId());
        params.put("applicantDeptName", approval.getApplicantDeptName());
        params.put("applyReason", approval.getApplyReason());
        params.put("applyTime", approval.getApplyTime());
        params.put("currentNode", approval.getCurrentNode());
        params.put("approvalStatus", approval.getApprovalStatus());
        params.put("approverUserId", approval.getApproverUserId());
        params.put("approverUserName", approval.getApproverUserName());
        params.put("approveTime", approval.getApproveTime());
        params.put("approveComment", approval.getApproveComment());
        params.put("changeDetail", approval.getChangeDetail());
        return params;
    }

    /**
     * 内存分页（用于待办列表等 DAO 不直接支持分页的场景）
     */
    private <T> PageResult<T> paginateInMemory(List<T> all, int pageNum, int pageSize) {
        int total = all.size();
        int offset = (pageNum - 1) * pageSize;
        List<T> page;
        if (offset >= total) {
            page = Collections.emptyList();
        } else {
            int toIndex = Math.min(offset + pageSize, total);
            page = new ArrayList<>(all.subList(offset, toIndex));
        }
        return new PageResult<>(page, total, pageNum, pageSize);
    }
}
