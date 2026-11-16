package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.dto.BusinessDomainCreateRequest;
import avicit.form.datagovernance.dto.BusinessDomainUpdateRequest;
import avicit.form.datagovernance.entity.BusinessDomain;

import java.util.List;
import java.util.Map;

/**
 * 业务域 Service 接口
 *
 * <p>继承 {@link IService}，自动获得通用 CRUD 契约；
 * 同时保留业务域特有的树形结构、Map 参数增删改等业务方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public interface IBusinessDomainService extends IService<BusinessDomain> {

    /**
     * 获取业务域树状结构
     *
     * @return 业务域树
     */
    List<BusinessDomain> getDomainTree();

    /**
     * 获取业务域扁平列表
     *
     * @return 业务域列表
     */
    List<BusinessDomain> getDomainList();

    /**
     * 根据ID获取业务域详情
     *
     * @param id 业务域ID
     * @return 业务域详情
     */
    BusinessDomain getDomainById(Long id);

    /**
     * 新增业务域
     *
     * @param params 业务域参数（前端字段 owner 已由 Controller 映射为 ownerUser）
     */
    void addDomain(Map<String, Object> params);

    /**
     * 新增业务域（DTO 入参重载）
     * <p>将 DTO 转 Map 后委托给 {@link #addDomain(Map)}，保留原 Map 方法以兼容旧调用。</p>
     *
     * @param request 新增请求 DTO
     */
    void addDomain(BusinessDomainCreateRequest request);

    /**
     * 修改业务域
     *
     * @param params 业务域参数（含 id）
     */
    void updateDomain(Map<String, Object> params);

    /**
     * 修改业务域（DTO 入参重载）
     * <p>将 path id 与 DTO 字段合并为 Map 后委托给 {@link #updateDomain(Map)}，保留原 Map 方法以兼容旧调用。</p>
     *
     * @param id      业务域主键（来自 path）
     * @param request 更新请求 DTO
     */
    void updateDomain(Long id, BusinessDomainUpdateRequest request);

    /**
     * 删除业务域
     *
     * <p>校验：存在子节点或关联表时不允许删除</p>
     *
     * @param id 业务域ID
     * @return 是否删除成功
     */
    boolean deleteDomain(Long id);
}
