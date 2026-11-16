package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.DataPermRequest;

import java.util.List;

/**
 * 数据权限申请 Service 接口
 *
 * <p>继承 {@link IService}，自动获得通用 CRUD 契约。
 * 同时声明权限申请相关业务方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public interface IDataPermRequestService extends IService<DataPermRequest> {

    /** 提交权限申请 */
    DataPermRequest submit(DataPermRequest request);

    /** 查询我的申请 */
    List<DataPermRequest> findByApplicant(String applicant);

    /** 按申请人和状态查询 */
    List<DataPermRequest> findByApplicantAndStatus(String applicant, String status);

    /** 查询所有申请（管理端） */
    List<DataPermRequest> findAll();

    /** 根据ID查询 */
    DataPermRequest findById(Long id);

    /** 审批回写（外部流程引擎调用） */
    void reviewResult(Long id, String status, String reviewer, String reviewComment);

    /** 检查用户是否对某对象有有效审批 */
    boolean hasActiveApproval(String applicant, String objectType, String targetRef);

    /**
     * 查询我的权限列表（V3.8.0）
     * <p>返回已审批通过且未过期的权限记录，分页。</p>
     * @param applicant 申请人
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 分页权限列表
     */
    PageResult<DataPermRequest> getMyPermissions(String applicant, int pageNum, int pageSize);
}
