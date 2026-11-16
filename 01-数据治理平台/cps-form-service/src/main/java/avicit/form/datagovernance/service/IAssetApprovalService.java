package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.AssetApprovalRequest;
import avicit.form.datagovernance.entity.AssetApproval;

/**
 * 资产审批 Service 接口
 *
 * <p>定义资产审批单的提交、更新、审批操作及待办/全量分页查询契约。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
public interface IAssetApprovalService {

    /**
     * 提交资产审批申请
     *
     * @param approval 审批单实体（含申请人、业务对象、审批类型等）
     * @return 新建后的审批单（含主键）
     */
    AssetApproval submit(AssetApproval approval);

    /**
     * 更新审批单（仅更新非空字段）
     *
     * @param id       审批单主键
     * @param approval 审批单实体
     */
    void update(Long id, AssetApproval approval);

    /**
     * 审批操作（通过/驳回）
     *
     * @param id      审批单主键（来自 path）
     * @param request 审批请求 DTO（含 action、comment）
     * @return 审批后的审批单
     */
    AssetApproval approve(Long id, AssetApprovalRequest request);

    /**
     * 查询我的待办审批单（分页）
     *
     * @param approverUserId 审批人用户ID
     * @param pageNum         当前页码
     * @param pageSize        每页条数
     * @return 分页结果
     */
    PageResult<AssetApproval> getTodo(Long approverUserId, Integer pageNum, Integer pageSize);

    /**
     * 查询全部审批单（分页）
     *
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    PageResult<AssetApproval> getAll(Integer pageNum, Integer pageSize);
}
