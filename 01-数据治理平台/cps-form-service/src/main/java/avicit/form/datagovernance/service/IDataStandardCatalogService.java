package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.dto.DataStandardCatalogCreateRequest;
import avicit.form.datagovernance.dto.DataStandardCatalogUpdateRequest;
import avicit.form.datagovernance.entity.DataStandardCatalog;

import java.util.List;

/**
 * 标准目录 Service 接口
 *
 * <p>继承 {@link IService}，自动获得通用 CRUD 契约，同时保留原有业务方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public interface IDataStandardCatalogService extends IService<DataStandardCatalog> {

    /**
     * 获取目录树
     */
    List<DataStandardCatalog> getCatalogTree();

    /**
     * 分页查询目录
     */
    PageResult<DataStandardCatalog> getCatalogPage(String keyword, int pageNum, int pageSize);

    /**
     * 查询目录详情
     */
    DataStandardCatalog getCatalogDetail(Long id);

    /**
     * 按编码查询
     */
    DataStandardCatalog getCatalogByCode(String catalogCode);

    /**
     * 按父目录ID查询子目录
     */
    List<DataStandardCatalog> getCatalogsByParentId(Long parentId);

    /**
     * 按业务域ID查询
     */
    List<DataStandardCatalog> getCatalogsByDomainId(Long domainId);

    /**
     * 新增目录
     */
    void addCatalog(DataStandardCatalog catalogData);

    /**
     * 新增目录（DTO 入参重载）
     * <p>将 DTO 转为 Entity 后委托给 {@link #addCatalog(DataStandardCatalog)}，保留原 Entity 方法以兼容旧调用。</p>
     *
     * @param request 新增请求 DTO
     */
    void addCatalog(DataStandardCatalogCreateRequest request);

    /**
     * 更新目录
     */
    void updateCatalog(DataStandardCatalog catalogData);

    /**
     * 更新目录（DTO 入参重载）
     * <p>将 path id 与 DTO 字段合并为 Entity 后委托给 {@link #updateCatalog(DataStandardCatalog)}。</p>
     *
     * @param id      目录主键（来自 path）
     * @param request 更新请求 DTO
     */
    void updateCatalog(Long id, DataStandardCatalogUpdateRequest request);

    /**
     * 删除目录（需确保无子目录）
     */
    void deleteCatalog(Long id);
}
