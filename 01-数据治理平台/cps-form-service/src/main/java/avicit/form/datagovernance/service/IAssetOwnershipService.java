package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.AssetOwnershipCreateRequest;
import avicit.form.datagovernance.entity.AssetOwnership;

/**
 * 资产权属 Service 接口
 *
 * <p>定义业务对象三类权属（归属方/处理方/运营方）的登记、更新、查询契约。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
public interface IAssetOwnershipService {

    /**
     * 登记资产权属
     *
     * @param request 权属登记请求 DTO
     * @return 登记后的权属信息（含主键）
     */
    AssetOwnership create(AssetOwnershipCreateRequest request);

    /**
     * 更新资产权属
     *
     * @param id      权属主键（来自 path）
     * @param request 权属登记请求 DTO
     */
    void update(Long id, AssetOwnershipCreateRequest request);

    /**
     * 根据业务对象ID查询权属信息
     *
     * @param businessObjectId 业务对象ID
     * @return 权属信息，不存在返回 null
     */
    AssetOwnership getByBusinessObjectId(Long businessObjectId);

    /**
     * 分页查询资产权属列表
     *
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    PageResult<AssetOwnership> list(Integer pageNum, Integer pageSize);
}
